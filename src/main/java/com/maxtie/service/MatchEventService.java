package com.maxtie.service;

import com.maxtie.dto.request.MatchEventRequest;
import com.maxtie.dto.response.MatchEventResponse;
import com.maxtie.entity.Event;
import com.maxtie.entity.EventTeam;
import com.maxtie.entity.MatchEvent;
import com.maxtie.entity.Player;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchEventKind;
import com.maxtie.repository.MatchEventRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchEventService {

    private final MatchEventRepository matchEventRepository;
    private final EventService eventService;
    private final PlayerService playerService;

    /**
     * Log a match event (creator/admin only). Only permitted while the match is
     * Ongoing or Finished. Validates the team belongs to the event, each slot is
     * attributed by exactly one of player id / guest name, and the kind's required
     * slots are present.
     */
    @Transactional
    public MatchEventResponse log(Long eventId, MatchEventRequest req, Player requester) {
        Event event = eventService.findOrThrow(eventId);
        if (!eventService.canManage(event, requester))
            throw new AccessDeniedException("Only the event creator or an admin can log match events");

        EventStatus effective = EventService.computeStatus(event.getStatus(), event.getDatetime(), OffsetDateTime.now());
        if (effective != EventStatus.ONGOING && effective != EventStatus.FINISHED)
            throw new IllegalStateException("Match events can only be logged while the match is ongoing or finished");

        EventTeam team = event.getTeams().stream()
            .filter(t -> t.getId().equals(req.eventTeamId()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Team does not belong to this event"));

        MatchEvent me = new MatchEvent();
        me.setEvent(event);
        me.setEventTeam(team);
        me.setKind(req.kind());
        me.setMinute(req.minute()); // already validated >= 1 by bean validation

        resolvePrimary(me, req, event);
        resolveSecondary(me, req, event);

        validateRequiredSlots(me);

        return toResponse(matchEventRepository.save(me));
    }

    /** Resolve the primary slot (scorer / player IN / carded player). Required. */
    private void resolvePrimary(MatchEvent me, MatchEventRequest req, Event event) {
        if (req.primaryPlayerId() != null) {
            me.setPrimaryPlayer(requireParticipant(event, req.primaryPlayerId()));
        } else if (hasText(req.primaryGuestName())) {
            me.setPrimaryGuestName(req.primaryGuestName().trim());
        }
    }

    /** Resolve the secondary slot (assist / player OUT). Optional for goals. */
    private void resolveSecondary(MatchEvent me, MatchEventRequest req, Event event) {
        if (req.secondaryPlayerId() != null) {
            me.setSecondaryPlayer(requireParticipant(event, req.secondaryPlayerId()));
        } else if (hasText(req.secondaryGuestName())) {
            me.setSecondaryGuestName(req.secondaryGuestName().trim());
        }
    }

    private void validateRequiredSlots(MatchEvent me) {
        boolean hasPrimary = me.getPrimaryPlayer() != null || hasText(me.getPrimaryGuestName());
        if (!hasPrimary)
            throw new IllegalArgumentException("A player or guest must be specified");

        if (me.getKind() == MatchEventKind.SUBSTITUTION) {
            boolean hasSecondary = me.getSecondaryPlayer() != null || hasText(me.getSecondaryGuestName());
            if (!hasSecondary)
                throw new IllegalArgumentException("A substitution requires both the player coming on and going off");
        }

        // The same participant cannot fill both slots (scorer==assist, in==out).
        if (isSameParticipant(me))
            throw new IllegalArgumentException("The same player cannot fill both slots");
    }

    /** True when the primary and secondary slots reference the same participant. */
    private boolean isSameParticipant(MatchEvent me) {
        if (me.getPrimaryPlayer() != null && me.getSecondaryPlayer() != null)
            return me.getPrimaryPlayer().getId().equals(me.getSecondaryPlayer().getId());
        if (hasText(me.getPrimaryGuestName()) && hasText(me.getSecondaryGuestName()))
            return me.getPrimaryGuestName().equalsIgnoreCase(me.getSecondaryGuestName());
        return false;
    }

    /** Ensure the referenced player is actually registered for the event. */
    private Player requireParticipant(Event event, Long playerId) {
        return event.getPlayers().stream()
            .filter(p -> p.getId().equals(playerId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Player " + playerId + " is not registered for this event"));
    }

    @Transactional(readOnly = true)
    public List<MatchEventResponse> list(Long eventId) {
        return matchEventRepository.findByEvent_IdOrderByIdAsc(eventId).stream()
            .map(this::toResponse)
            .toList();
    }

    /** Timeline (insertion order) plus manual + derived score for an event. */
    @Transactional(readOnly = true)
    public com.maxtie.dto.response.MatchTimelineResponse timeline(Long eventId) {
        Event event = eventService.findOrThrow(eventId);
        List<MatchEventResponse> events = matchEventRepository.findByEvent_IdOrderByIdAsc(eventId).stream()
            .map(this::toResponse)
            .toList();
        return new com.maxtie.dto.response.MatchTimelineResponse(
            event.getResult(), derivedScore(event), events);
    }

    @Transactional
    public void delete(Long matchEventId, Player requester) {
        MatchEvent me = matchEventRepository.findById(matchEventId)
            .orElseThrow(() -> new EntityNotFoundException("Match event not found: " + matchEventId));
        if (!eventService.canManage(me.getEvent(), requester))
            throw new AccessDeniedException("Only the event creator or an admin can delete match events");
        matchEventRepository.delete(me);
    }

    /**
     * Derived score string "home-away" from logged goals, home side first. Returns
     * null when no goals have been logged (caller falls back to the manual result).
     */
    @Transactional(readOnly = true)
    public String derivedScore(Event event) {
        List<EventTeam> ordered = event.getTeams().stream()
            .sorted(Comparator.comparingInt((EventTeam t) -> sideRank(t.getSide()))
                .thenComparing(EventTeam::getId))
            .toList();
        if (ordered.size() < 2) return null;

        long total = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordered.size(); i++) {
            long goals = matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(
                event.getId(), ordered.get(i).getId(), MatchEventKind.GOAL);
            total += goals;
            if (i > 0) sb.append('-');
            sb.append(goals);
        }
        return total > 0 ? sb.toString() : null;
    }

    private int sideRank(String side) {
        if (side == null) return 2;
        return switch (side.toLowerCase()) {
            case "home" -> 0;
            case "away" -> 1;
            default -> 2;
        };
    }

    private boolean hasText(String s) { return s != null && !s.isBlank(); }

    private MatchEventResponse toResponse(MatchEvent me) {
        return new MatchEventResponse(
            me.getId(),
            me.getKind(),
            me.getEventTeam().getId(),
            me.getEventTeam().getName(),
            me.getMinute(),
            me.getPrimaryPlayer() != null ? me.getPrimaryPlayer().getId() : null,
            label(me.getPrimaryPlayer(), me.getPrimaryGuestName()),
            me.getSecondaryPlayer() != null ? me.getSecondaryPlayer().getId() : null,
            label(me.getSecondaryPlayer(), me.getSecondaryGuestName())
        );
    }

    /** Display label for a slot: registered player's name, else guest name, else null. */
    private String label(Player player, String guestName) {
        if (player != null) return player.getName();
        return hasText(guestName) ? guestName : null;
    }
}
