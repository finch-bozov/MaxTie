package com.maxtie.service;

import com.maxtie.dto.request.FeedbackRequest;
import com.maxtie.dto.response.FeedbackResponse;
import com.maxtie.entity.*;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.PlayerAttribute;
import com.maxtie.repository.EventFeedbackRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final EventFeedbackRepository feedbackRepository;
    private final EventService eventService;

    /**
     * Finished events the player was registered for but has not yet left feedback on,
     * most recent first.
     */
    @Transactional
    public List<com.maxtie.dto.response.EventResponse> pendingForPlayer(Player player) {
        Set<Long> done = new HashSet<>(feedbackRepository.findEventIdsByPlayerId(player.getId()));
        return eventService.listForPlayer(player).stream()
            .filter(e -> e.status() == EventStatus.FINISHED && !done.contains(e.id()))
            .sorted(java.util.Comparator.comparing(com.maxtie.dto.response.EventResponse::datetime).reversed())
            .toList();
    }

    /** Submit or update (upsert) the requester's feedback for a finished event. */
    @Transactional
    public FeedbackResponse submit(Long eventId, FeedbackRequest req, Player requester) {
        Event event = eventService.findOrThrow(eventId);

        // Must be finished (use the clock-accurate status).
        EventStatus effective = EventService.computeStatus(event.getStatus(), event.getDatetime(), OffsetDateTime.now());
        if (effective != EventStatus.FINISHED)
            throw new IllegalStateException("Feedback can only be submitted for finished events");

        // Must have been registered for the event.
        boolean registered = event.getPlayers().stream().anyMatch(p -> p.getId().equals(requester.getId()));
        if (!registered)
            throw new AccessDeniedException("Only players registered for the event can submit feedback");

        Map<Long, Player> participants = event.getPlayers().stream()
            .collect(Collectors.toMap(Player::getId, p -> p));

        // Validate MVP is a participant (if provided).
        if (req.mvpPlayerId() != null && !participants.containsKey(req.mvpPlayerId()))
            throw new IllegalArgumentException("MVP must be a player in this event");

        EventFeedback fb = feedbackRepository.findByEvent_IdAndPlayer_Id(eventId, requester.getId())
            .orElseGet(() -> {
                EventFeedback f = new EventFeedback();
                f.setEvent(event);
                f.setPlayer(requester);
                return f;
            });

        fb.setMatchVibe(req.matchVibe());
        fb.setTeamBalance(req.teamBalance());
        fb.setMatchRating(req.matchRating());
        fb.setWouldPlayAgain(req.wouldPlayAgain());
        fb.setMvp(req.mvpPlayerId() != null ? participants.get(req.mvpPlayerId()) : null);

        // Reconcile the per-player ratings in place (avoid delete+insert of the
        // same (feedback, rated_player) key within one flush).
        List<FeedbackRequest.PlayerRatingInput> inputs = req.ratings() != null ? req.ratings() : List.of();
        Set<Long> seen = new HashSet<>();
        Map<Long, EventFeedbackRating> existingByRated = fb.getRatings().stream()
            .collect(Collectors.toMap(r -> r.getRatedPlayer().getId(), r -> r));

        for (FeedbackRequest.PlayerRatingInput in : inputs) {
            if (in.playerId().equals(requester.getId()))
                throw new IllegalArgumentException("You cannot rate yourself");
            Player rated = participants.get(in.playerId());
            if (rated == null)
                throw new IllegalArgumentException("Rated player " + in.playerId() + " is not in this event");
            if (!seen.add(in.playerId()))
                throw new IllegalArgumentException("Duplicate rating for player " + in.playerId());

            EventFeedbackRating r = existingByRated.get(in.playerId());
            if (r == null) {
                r = new EventFeedbackRating();
                r.setFeedback(fb);
                r.setRatedPlayer(rated);
                fb.getRatings().add(r);
            }
            r.setNoShow(in.noShow());
            r.setRating(in.noShow() ? null : in.rating());

            // Detailed attribute ratings replace any previous set; ignored for no-shows.
            r.getAttributes().clear();
            if (!in.noShow() && in.attributes() != null) {
                for (Map.Entry<PlayerAttribute, Short> a : in.attributes().entrySet()) {
                    Short value = a.getValue();
                    if (value == null) continue;
                    if (value < PlayerAttribute.MIN || value > PlayerAttribute.MAX)
                        throw new IllegalArgumentException(
                            a.getKey().getLabel() + " must be between " + PlayerAttribute.MIN + " and " + PlayerAttribute.MAX);
                    r.getAttributes().put(a.getKey(), value);
                }
            }
        }

        // Remove ratings for players no longer present in the submission.
        fb.getRatings().removeIf(r -> !seen.contains(r.getRatedPlayer().getId()));

        return toResponse(feedbackRepository.save(fb));
    }

    /** The requester's own feedback for an event, or null if none yet. */
    @Transactional(readOnly = true)
    public FeedbackResponse myFeedback(Long eventId, Player requester) {
        return feedbackRepository.findByEvent_IdAndPlayer_Id(eventId, requester.getId())
            .map(this::toResponse)
            .orElse(null);
    }

    /**
     * Aggregate summary of all feedback for an event (creator/admin only). Rolls up
     * response count, average match rating, would-play-again rate, vibe/balance
     * distributions, an MVP leaderboard, and per-player received-rating summaries.
     */
    @Transactional(readOnly = true)
    public com.maxtie.dto.response.FeedbackAggregateResponse aggregate(Long eventId, Player requester) {
        Event event = eventService.findOrThrow(eventId);
        if (!eventService.canManage(event, requester))
            throw new AccessDeniedException("Only the event creator or an admin can view feedback results");

        List<EventFeedback> all = feedbackRepository.findByEvent_Id(eventId);
        long registered = event.getPlayers().size();
        long responses = all.size();

        Double avgRating = all.stream()
            .map(EventFeedback::getMatchRating)
            .filter(java.util.Objects::nonNull)
            .mapToInt(Short::intValue)
            .average().stream().boxed().findFirst().orElse(null);
        Double avgRatingRounded = avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : null;

        Double wouldPlayAgainPct = null;
        if (responses > 0) {
            long yes = all.stream().filter(EventFeedback::isWouldPlayAgain).count();
            wouldPlayAgainPct = Math.round((yes * 1000.0 / responses)) / 10.0;
        }

        // Distributions keyed by the enum display label, preserving enum order.
        Map<String, Long> vibeCounts = new java.util.LinkedHashMap<>();
        for (com.maxtie.enums.MatchVibe v : com.maxtie.enums.MatchVibe.values()) vibeCounts.put(v.getValue(), 0L);
        for (EventFeedback fb : all)
            if (fb.getMatchVibe() != null)
                vibeCounts.merge(fb.getMatchVibe().getValue(), 1L, Long::sum);

        Map<String, Long> balanceCounts = new java.util.LinkedHashMap<>();
        for (com.maxtie.enums.TeamBalance b : com.maxtie.enums.TeamBalance.values()) balanceCounts.put(b.getValue(), 0L);
        for (EventFeedback fb : all)
            if (fb.getTeamBalance() != null)
                balanceCounts.merge(fb.getTeamBalance().getValue(), 1L, Long::sum);

        // MVP leaderboard: count votes per voted player, most first.
        Map<Long, long[]> mvpVotes = new java.util.HashMap<>();      // playerId -> [votes]
        Map<Long, String> playerNames = new java.util.HashMap<>();
        for (EventFeedback fb : all) {
            if (fb.getMvp() != null) {
                Long pid = fb.getMvp().getId();
                playerNames.put(pid, fb.getMvp().getName());
                mvpVotes.computeIfAbsent(pid, k -> new long[1])[0]++;
            }
        }
        List<com.maxtie.dto.response.FeedbackAggregateResponse.MvpTally> mvpBoard = mvpVotes.entrySet().stream()
            .map(e -> new com.maxtie.dto.response.FeedbackAggregateResponse.MvpTally(
                e.getKey(), playerNames.get(e.getKey()), e.getValue()[0]))
            .sorted(java.util.Comparator.comparingLong(
                com.maxtie.dto.response.FeedbackAggregateResponse.MvpTally::votes).reversed())
            .toList();

        // Per-player received ratings: sum, count of numeric ratings, no-show count.
        Map<Long, double[]> ratingAcc = new java.util.HashMap<>(); // playerId -> [sum, count, noShow]
        Map<Long, String> ratedNames = new java.util.HashMap<>();
        for (EventFeedback fb : all) {
            for (EventFeedbackRating r : fb.getRatings()) {
                Long pid = r.getRatedPlayer().getId();
                ratedNames.put(pid, r.getRatedPlayer().getName());
                double[] acc = ratingAcc.computeIfAbsent(pid, k -> new double[3]);
                if (r.isNoShow()) {
                    acc[2]++;
                } else if (r.getRating() != null) {
                    acc[0] += r.getRating();
                    acc[1]++;
                }
            }
        }
        List<com.maxtie.dto.response.FeedbackAggregateResponse.PlayerRatingSummary> playerRatings =
            ratingAcc.entrySet().stream()
                .map(e -> {
                    double[] acc = e.getValue();
                    Double avg = acc[1] > 0 ? Math.round((acc[0] / acc[1]) * 10.0) / 10.0 : null;
                    return new com.maxtie.dto.response.FeedbackAggregateResponse.PlayerRatingSummary(
                        e.getKey(), ratedNames.get(e.getKey()), avg, (long) acc[1], (long) acc[2]);
                })
                .sorted((a, b) -> {
                    double av = a.averageRating() != null ? a.averageRating() : -1;
                    double bv = b.averageRating() != null ? b.averageRating() : -1;
                    return Double.compare(bv, av);
                })
                .toList();

        return new com.maxtie.dto.response.FeedbackAggregateResponse(
            registered, responses, avgRatingRounded, wouldPlayAgainPct,
            vibeCounts, balanceCounts, mvpBoard, playerRatings
        );
    }

    private FeedbackResponse toResponse(EventFeedback fb) {
        List<FeedbackResponse.PlayerRatingOutput> ratings = fb.getRatings().stream()
            .map(r -> new FeedbackResponse.PlayerRatingOutput(
                r.getRatedPlayer().getId(),
                r.getRatedPlayer().getName(),
                r.getRating(),
                r.isNoShow(),
                new java.util.LinkedHashMap<>(r.getAttributes())
            )).toList();
        return new FeedbackResponse(
            fb.getId(),
            fb.getEvent().getId(),
            fb.getPlayer().getId(),
            fb.getMatchVibe(),
            fb.getTeamBalance(),
            fb.getMatchRating(),
            fb.isWouldPlayAgain(),
            fb.getMvp() != null ? fb.getMvp().getId() : null,
            ratings
        );
    }
}
