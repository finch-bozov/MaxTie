package com.maxtie.service;

import com.maxtie.dto.request.EventRequest;
import com.maxtie.dto.request.SetTeamsRequest;
import com.maxtie.dto.response.*;
import com.maxtie.entity.*;
import com.maxtie.enums.*;
import com.maxtie.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventTeamRepository eventTeamRepository;
    private final EventWaitlistRepository waitlistRepository;
    private final PlayerService playerService;
    private final com.maxtie.repository.MatchEventRepository matchEventRepository;

    /** Assumed match length; after this an ongoing match is considered finished. */
    public static final java.time.Duration MATCH_DURATION = java.time.Duration.ofHours(1);

    /**
     * The status an event should have right now based on the clock.
     * CANCELLED is terminal and never auto-transitions. Only WILL_BE_PLAYED and
     * ONGOING are time-driven; FINISHED is terminal.
     */
    public static EventStatus computeStatus(EventStatus current, OffsetDateTime datetime, OffsetDateTime now) {
        if (current == EventStatus.CANCELLED || current == EventStatus.FINISHED) return current;
        OffsetDateTime end = datetime.plus(MATCH_DURATION);
        if (!now.isBefore(end)) return EventStatus.FINISHED;       // now >= start + duration
        if (!now.isBefore(datetime)) return EventStatus.ONGOING;   // start <= now < end
        return EventStatus.WILL_BE_PLAYED;
    }

    /**
     * Persist time-based status transitions for all active events. Invoked by the
     * scheduler. Returns the number of events updated.
     */
    @Transactional
    public int transitionDueEvents() {
        OffsetDateTime now = OffsetDateTime.now();
        int changed = 0;
        for (Event e : eventRepository.findByArchivedAtIsNull(Pageable.unpaged())) {
            EventStatus target = computeStatus(e.getStatus(), e.getDatetime(), now);
            if (target != e.getStatus()) {
                boolean becameFinished = target == EventStatus.FINISHED;
                e.setStatus(target);
                eventRepository.save(e);
                changed++;
                // When an occurrence finishes, the series' active window shrinks, so
                // top it back up (e.g. A finished -> ensure B and C now exist).
                if (becameFinished && e.getRecurrenceType() != RecurrenceType.NONE) {
                    ensureSeriesWindow(e);
                }
            }
        }
        return changed;
    }

    public Page<EventResponse> list(Pageable pageable) {
        return eventRepository.findByArchivedAtIsNull(pageable).map(this::toResponse);
    }

    public Page<EventResponse> listByStatus(EventStatus status, Pageable pageable) {
        return eventRepository.findByStatusAndArchivedAtIsNull(status, pageable).map(this::toResponse);
    }

    /**
     * Paginated listing composing all optional filters: status, match type,
     * date range (inclusive), and "only events this player is registered for".
     */
    public Page<EventResponse> listFiltered(
        EventStatus status,
        boolean anyStatus,
        MatchType matchType,
        OffsetDateTime dateFrom,
        OffsetDateTime dateTo,
        boolean registeredFor,
        Player player,
        Pageable pageable
    ) {
        Specification<Event> spec = (root, query, cb) -> cb.isNull(root.get("archivedAt"));

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        } else if (!anyStatus) {
            // Default view hides terminal events: only upcoming/ongoing matches are
            // shown unless the caller asks for a specific status or for any status.
            spec = spec.and((root, query, cb) -> root.get("status").in(
                EventStatus.WILL_BE_PLAYED, EventStatus.ONGOING));
        }
        if (matchType != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("matchType"), matchType));
        }
        if (dateFrom != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("datetime"), dateFrom));
        }
        if (dateTo != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("datetime"), dateTo));
        }
        if (registeredFor && player != null) {
            spec = spec.and((root, query, cb) -> {
                query.distinct(true);
                return cb.equal(root.join("players").get("id"), player.getId());
            });
        }

        return eventRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional
    public EventResponse get(Long id) {
        return toResponse(findOrThrow(id));
    }

    /** All non-archived events the given player is registered for. */
    @Transactional
    public List<EventResponse> listForPlayer(Player player) {
        return eventRepository.findByPlayers_IdAndArchivedAtIsNull(player.getId()).stream()
            .map(this::toResponse)
            .toList();
    }

    /**
     * Past occurrences of the recurrence series that the given event belongs to:
     * every occurrence (root + children) whose scheduled time is before now,
     * excluding the event itself, newest first. Paginated. Readable by any
     * authenticated player. Returns an empty page for a standalone (non-recurring)
     * event with no past siblings.
     */
    @Transactional
    public Page<EventResponse> listSeriesHistory(Long eventId, Pageable pageable) {
        Event event = findOrThrow(eventId);
        Event root = seriesRoot(event);
        OffsetDateTime now = OffsetDateTime.now();
        Pageable sorted = PageRequest.of(
            pageable.getPageNumber(),
            pageable.getPageSize(),
            Sort.by(Sort.Direction.DESC, "datetime"));
        return eventRepository.findSeriesHistory(root.getId(), eventId, now, sorted)
            .map(this::toResponse);
    }

    /** The authenticated player leaves an event they are registered for. */
    @Transactional
    public void unregister(Long eventId, Player player) {
        Event event = findOrThrow(eventId);
        if (!event.getPlayers().contains(player)) {
            // Also clear a waitlist entry if they were only waiting.
            Optional<EventWaitlist> entry = waitlistRepository.findByEventIdAndPlayerId(eventId, player.getId());
            if (entry.isPresent()) {
                waitlistRepository.delete(entry.get());
                return;
            }
            throw new IllegalStateException("Not registered for this event");
        }
        event.getPlayers().remove(player);
        event.getTeams().forEach(t -> t.getPlayers().remove(player));
        eventRepository.save(event);
        promoteFromWaitlist(event);
    }

    @Transactional
    public EventResponse create(EventRequest req, Player creator) {
        Event event = applyRequest(new Event(), req);
        event.setCreatedBy(creator);
        initTeamsForEvent(event);
        Event saved = eventRepository.save(event);
        // For a recurring series, eagerly materialise the rolling window of upcoming
        // occurrences (this one + the next) so the list shows A and B right away.
        ensureSeriesWindow(saved);
        return toResponse(saved);
    }

    @Transactional
    public EventResponse update(Long id, EventRequest req, Player requester) {
        Event event = findOrThrow(id);
        checkEditPermission(event, requester);
        if (event.getStatus() == EventStatus.CANCELLED)
            throw new IllegalStateException("A cancelled event cannot be modified");
        applyRequest(event, req);
        return toResponse(eventRepository.save(event));
    }

    /**
     * Set or clear the manual result override (creator/admin only). A blank value
     * clears the override, so the displayed score falls back to the goal-derived
     * one. The scorer list is independent and is left untouched either way.
     */
    @Transactional
    public EventResponse setResult(Long id, String result, Player requester) {
        Event event = findOrThrow(id);
        checkEditPermission(event, requester);
        String trimmed = result != null ? result.trim() : null;
        event.setResult(trimmed == null || trimmed.isEmpty() ? null : trimmed);
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public void cancel(Long id, boolean wholeSeries, Player requester) {
        Event event = findOrThrow(id);
        checkEditPermission(event, requester);
        if (event.getStatus() == EventStatus.CANCELLED)
            throw new IllegalStateException("Event is already cancelled");
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);

        if (wholeSeries && event.getParentEvent() != null) {
            eventRepository.findAll().stream()
                .filter(e -> event.getParentEvent().equals(e.getParentEvent())
                    && e.getStatus() == EventStatus.WILL_BE_PLAYED)
                .forEach(e -> {
                    e.setStatus(EventStatus.CANCELLED);
                    eventRepository.save(e);
                });
            Event parent = event.getParentEvent();
            parent.setRecurrenceUntil(event.getDatetime());
            eventRepository.save(parent);
        }
    }

    /**
     * Reinstate a cancelled occurrence back to "Will Be Played", provided its
     * scheduled time has not yet passed. Single occurrence only — does not touch
     * the parent series or sibling occurrences.
     */
    @Transactional
    public EventResponse reinstate(Long id, Player requester) {
        Event event = findOrThrow(id);
        checkEditPermission(event, requester);
        if (event.getStatus() != EventStatus.CANCELLED)
            throw new IllegalStateException("Only a cancelled event can be reinstated");
        if (event.getDatetime().isBefore(OffsetDateTime.now()))
            throw new IllegalStateException("Cannot reinstate an event whose scheduled time has passed");
        event.setStatus(EventStatus.WILL_BE_PLAYED);
        return toResponse(eventRepository.save(event));
    }

    /**
     * Replace the full composition of an event's teams: registered app players
     * (by id) and free-text guest names. Creator/admin only. Validates that each
     * targeted team belongs to the event, each assigned player is registered for
     * the event, and no player is assigned to more than one team.
     */
    @Transactional
    public EventResponse setTeams(Long eventId, SetTeamsRequest req, Player requester) {
        Event event = findOrThrow(eventId);
        checkEditPermission(event, requester);

        Map<Long, EventTeam> teamsById = event.getTeams().stream()
            .collect(Collectors.toMap(EventTeam::getId, t -> t));
        Map<Long, Player> registeredById = event.getPlayers().stream()
            .collect(Collectors.toMap(Player::getId, p -> p));

        Set<Long> assignedPlayers = new HashSet<>();
        int totalAssigned = 0;

        List<SetTeamsRequest.TeamComposition> comps =
            req.teams() != null ? req.teams() : List.of();

        for (SetTeamsRequest.TeamComposition comp : comps) {
            EventTeam team = teamsById.get(comp.eventTeamId());
            if (team == null)
                throw new IllegalArgumentException("Team " + comp.eventTeamId() + " does not belong to this event");

            Set<Player> newPlayers = new HashSet<>();
            List<Long> ids = comp.playerIds() != null ? comp.playerIds() : List.of();
            for (Long pid : ids) {
                Player p = registeredById.get(pid);
                if (p == null)
                    throw new IllegalArgumentException("Player " + pid + " is not registered for this event");
                if (!assignedPlayers.add(pid))
                    throw new IllegalArgumentException("Player " + pid + " assigned to more than one team");
                newPlayers.add(p);
            }
            team.setPlayers(newPlayers);

            List<String> guests = comp.guestPlayers() != null ? comp.guestPlayers() : List.of();
            String[] guestNames = guests.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
            team.setGuestPlayers(guestNames);

            totalAssigned += newPlayers.size() + guestNames.length;
        }

        if (totalAssigned > event.getMaxPlayers())
            throw new IllegalStateException(
                "Total players (" + totalAssigned + ") exceeds the event capacity of " + event.getMaxPlayers());

        return toResponse(eventRepository.save(event));
    }

    /**
     * Total number of occupied slots for an event: registered app players plus
     * guest (name-only) players assigned across all teams. Guests live on teams,
     * not in the event's player set, so both must be counted against capacity.
     */
    public int totalPlayerCount(Event event) {
        int guests = event.getTeams().stream()
            .mapToInt(t -> t.getGuestPlayers() != null ? t.getGuestPlayers().length : 0)
            .sum();
        return event.getPlayers().size() + guests;
    }

    @Transactional
    public void register(Long eventId, Player player) {
        Event event = findOrThrow(eventId);
        EventStatus effectiveStatus = computeStatus(event.getStatus(), event.getDatetime(), OffsetDateTime.now());
        if (effectiveStatus != EventStatus.WILL_BE_PLAYED)
            throw new AccessDeniedException("Registration is closed: the match is " + effectiveStatus.getValue());
        if (!event.isOpen()) throw new AccessDeniedException("Event is not open for registration");
        if (event.getPlayers().contains(player)) throw new IllegalStateException("Already registered");

        if (totalPlayerCount(event) >= event.getMaxPlayers()) {
            if (!event.isWaitlistEnabled()) throw new IllegalStateException("Event is full");
            if (waitlistRepository.existsByEventIdAndPlayerId(eventId, player.getId()))
                throw new IllegalStateException("Already on waitlist");
            EventWaitlist entry = new EventWaitlist();
            entry.setEvent(event);
            entry.setPlayer(player);
            waitlistRepository.save(entry);
            return;
        }

        event.getPlayers().add(player);
        assignToTeam(event, player);
        eventRepository.save(event);
    }

    /** Outcome of enrolling an invited player who accepted. */
    public enum EnrollResult { REGISTERED, WAITLISTED, ALREADY_IN }

    /**
     * Enroll a player who accepted an invitation. Behaviour (option ii):
     * if a slot is free the player is registered directly; otherwise they are
     * placed on the waitlist for the creator/admin to promote. An invitation
     * overrides a disabled waitlist — an invited player can always land on the
     * waitlist when the event is full, since the invite implies intent to let
     * them in. Idempotent: no-op if already registered or already waiting.
     */
    @Transactional
    public EnrollResult enrollFromInvitation(Long eventId, Player player) {
        Event event = findOrThrow(eventId);

        if (event.getPlayers().contains(player)) return EnrollResult.ALREADY_IN;
        if (waitlistRepository.existsByEventIdAndPlayerId(eventId, player.getId()))
            return EnrollResult.ALREADY_IN;

        if (totalPlayerCount(event) >= event.getMaxPlayers()) {
            EventWaitlist entry = new EventWaitlist();
            entry.setEvent(event);
            entry.setPlayer(player);
            waitlistRepository.save(entry);
            return EnrollResult.WAITLISTED;
        }

        event.getPlayers().add(player);
        assignToTeam(event, player);
        eventRepository.save(event);
        return EnrollResult.REGISTERED;
    }

    @Transactional
    public void removePlayer(Long eventId, Long playerId, Player requester) {
        Event event = findOrThrow(eventId);
        checkEditPermission(event, requester);
        Player player = playerService.findOrThrow(playerId);
        event.getPlayers().remove(player);
        event.getTeams().forEach(t -> t.getPlayers().remove(player));
        eventRepository.save(event);
        promoteFromWaitlist(event);
    }

    /**
     * Manually promote a specific waitlisted player into the event (creator/admin
     * only). Validates capacity and that the player is actually waiting.
     */
    @Transactional
    public EventResponse promoteWaitlistPlayer(Long eventId, Long playerId, Player requester) {
        Event event = findOrThrow(eventId);
        checkEditPermission(event, requester);
        EventWaitlist entry = waitlistRepository.findByEventIdAndPlayerId(eventId, playerId)
            .orElseThrow(() -> new IllegalStateException("Player is not on the waitlist"));
        if (totalPlayerCount(event) >= event.getMaxPlayers())
            throw new IllegalStateException("Event is full");
        event.getPlayers().add(entry.getPlayer());
        assignToTeam(event, entry.getPlayer());
        waitlistRepository.delete(entry);
        return toResponse(eventRepository.save(event));
    }

    private void promoteFromWaitlist(Event event) {
        while (totalPlayerCount(event) < event.getMaxPlayers()) {
            List<EventWaitlist> waiting = waitlistRepository.findByEventIdOrderByJoinedAtAsc(event.getId());
            if (waiting.isEmpty()) break;
            EventWaitlist next = waiting.get(0);
            event.getPlayers().add(next.getPlayer());
            assignToTeam(event, next.getPlayer());
            waitlistRepository.delete(next);
            eventRepository.save(event);
        }
    }

    private void assignToTeam(Event event, Player player) {
        event.getTeams().stream()
            .filter(t -> t.getPlayers().size() < event.getMaxPlayers() / 2)
            .findFirst()
            .ifPresent(t -> t.getPlayers().add(player));
    }

    // ---- Recurrence window management ------------------------------------

    /** How many upcoming (not-yet-finished) occurrences of a series to keep materialised. */
    public static final int WINDOW_SIZE = 2;

    /**
     * Resolve the root (first) occurrence of a recurrence series. The root is the
     * event with no parent; children carry a reference to it via parentEvent.
     */
    private Event seriesRoot(Event occurrence) {
        Event root = occurrence;
        while (root.getParentEvent() != null) {
            root = root.getParentEvent();
        }
        return root;
    }

    /**
     * Ensure a recurring series always has at least {@link #WINDOW_SIZE} active
     * (WILL_BE_PLAYED or ONGOING) occurrences materialised, up to its recurrence
     * end date. Idempotent and safe to call repeatedly: on create it produces the
     * first two occurrences (A + B); once A finishes it tops the window back up to
     * B + C, and so on. No-op for non-recurring events.
     */
    @Transactional
    public void ensureSeriesWindow(Event occurrence) {
        if (occurrence == null || occurrence.getRecurrenceType() == RecurrenceType.NONE) return;

        Event root = seriesRoot(occurrence);
        if (root.getRecurrenceType() == RecurrenceType.NONE) return;

        List<Event> series = eventRepository.findByIdOrParentEvent_Id(root.getId(), root.getId());

        long active = series.stream()
            .filter(e -> e.getArchivedAt() == null)
            .filter(e -> e.getStatus() == EventStatus.WILL_BE_PLAYED || e.getStatus() == EventStatus.ONGOING)
            .count();

        // Anchor generation on the latest-scheduled occurrence so we always append
        // forward in time regardless of which occurrence triggered the top-up.
        Event latest = series.stream()
            .max(Comparator.comparing(Event::getDatetime))
            .orElse(root);

        OffsetDateTime until = root.getRecurrenceUntil();
        OffsetDateTime cursor = latest.getDatetime();

        while (active < WINDOW_SIZE) {
            OffsetDateTime nextDatetime = nextOccurrence(cursor, root.getRecurrenceType());
            if (nextDatetime == null) break;
            if (until != null && nextDatetime.isAfter(until)) break;

            boolean exists = series.stream().anyMatch(e -> e.getDatetime().isEqual(nextDatetime));
            if (!exists) {
                Event next = copyOccurrence(root, nextDatetime);
                Event savedNext = eventRepository.save(next);
                series.add(savedNext);
                active++;
            }
            cursor = nextDatetime;
        }
    }

    /** The datetime of the occurrence following {@code base} for the given cadence. */
    private OffsetDateTime nextOccurrence(OffsetDateTime base, RecurrenceType type) {
        return switch (type) {
            case DAILY    -> base.plusDays(1);
            case WEEKLY   -> base.plusWeeks(1);
            case BIWEEKLY -> base.plusWeeks(2);
            case MONTHLY  -> base.plusMonths(1);
            default       -> null;
        };
    }

    /** Create (unsaved) a fresh occurrence of a series rooted at {@code root}. */
    private Event copyOccurrence(Event root, OffsetDateTime newDatetime) {
        Event copy = new Event();
        copy.setParentEvent(root);
        copy.setCreatedBy(root.getCreatedBy());
        copy.setLocation(root.getLocation());
        copy.setRegion(root.getRegion());
        copy.setMapsLink(root.getMapsLink());
        copy.setDatetime(newDatetime);
        copy.setMatchType(root.getMatchType());
        copy.setMaxPlayers(root.getMaxPlayers());
        copy.setPitchPrice(root.getPitchPrice());
        copy.setLanguage(root.getLanguage());
        copy.setRecurrenceType(root.getRecurrenceType());
        copy.setRecurrenceUntil(root.getRecurrenceUntil());
        copy.setOpen(root.isOpen());
        copy.setWaitlistEnabled(root.isWaitlistEnabled());
        copy.setStatus(EventStatus.WILL_BE_PLAYED);
        initTeamsForEvent(copy);
        return copy;
    }

    public void initTeamsForEvent(Event event) {
        EventTeam teamA = new EventTeam();
        teamA.setEvent(event);
        teamA.setName("Team A");
        teamA.setSide("home");

        EventTeam teamB = new EventTeam();
        teamB.setEvent(event);
        teamB.setName("Team B");
        teamB.setSide("away");

        event.getTeams().add(teamA);
        event.getTeams().add(teamB);
    }

    private Event applyRequest(Event event, EventRequest req) {
        event.setLocation(req.location());
        event.setDatetime(req.datetime());
        event.setMatchType(req.matchType());
        event.setMaxPlayers(req.maxPlayers());
        event.setRegion(req.region());
        event.setMapsLink(req.mapsLink());
        event.setPitchPrice(req.pitchPrice());
        event.setLanguage(req.language());
        event.setRecurrenceType(req.recurrenceType() != null ? req.recurrenceType() : RecurrenceType.NONE);
        event.setRecurrenceUntil(req.recurrenceUntil());
        event.setOpen(req.isOpen());
        event.setWaitlistEnabled(req.waitlistEnabled());
        return event;
    }

    private void checkEditPermission(Event event, Player requester) {
        boolean isCreator = event.getCreatedBy() != null && event.getCreatedBy().getId().equals(requester.getId());
        boolean isAdmin = requester.getRoles().contains(PlayerRole.ADMIN);
        if (!isCreator && !isAdmin) throw new AccessDeniedException("Not allowed to edit this event");
    }

    /**
     * Whether a player may manage an event (creator or admin). Exposed so other
     * services (e.g. invitations) can authorize manage-level actions consistently.
     */
    public boolean canManage(Event event, Player requester) {
        boolean isCreator = event.getCreatedBy() != null && event.getCreatedBy().getId().equals(requester.getId());
        boolean isAdmin = requester.getRoles().contains(PlayerRole.ADMIN);
        return isCreator || isAdmin;
    }

    public Event findOrThrow(Long id) {
        return eventRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Event not found: " + id));
    }

    public EventResponse toResponse(Event e) {
        List<PlayerResponse> players = e.getPlayers().stream()
            .map(playerService::toBasicResponse).toList();
        List<EventTeamResponse> teams = e.getTeams().stream()
            .sorted(Comparator.comparing(EventTeam::getId))
            .map(t -> new EventTeamResponse(
                t.getId(), t.getName(), t.getSide(),
                t.getTeam() != null ? t.getTeam().getId() : null,
                t.getPlayers().stream().map(playerService::toBasicResponse).toList(),
                t.getGuestPlayers() != null ? List.of(t.getGuestPlayers()) : List.of()
            )).toList();
        // Reflect the clock-accurate status even if the scheduler hasn't run yet.
        EventStatus effectiveStatus = computeStatus(e.getStatus(), e.getDatetime(), OffsetDateTime.now());
        Long createdById = e.getCreatedBy() != null ? e.getCreatedBy().getId() : null;
        List<PlayerResponse> waitlist = waitlistRepository.findByEventIdOrderByJoinedAtAsc(e.getId()).stream()
            .map(w -> playerService.toBasicResponse(w.getPlayer()))
            .toList();
        String derivedResult = derivedScore(e);
        return new EventResponse(
            e.getId(),
            e.getParentEvent() != null ? e.getParentEvent().getId() : null,
            createdById,
            e.getLocation(), e.getRegion(), e.getMapsLink(), e.getDatetime(), effectiveStatus,
            e.getMatchType(), e.getMaxPlayers(), e.getPitchPrice(), e.getLanguage(),
            e.getRecurrenceType(), e.getRecurrenceUntil(),
            e.isOpen(), e.isWaitlistEnabled(), waitlist.size(), e.getResult(), derivedResult, e.getFeedback(),
            players, waitlist, teams
        );
    }

    /**
     * Goal-derived score "home-away" (home side first) from logged goals, or null
     * when no goals exist. Mirrors MatchEventService so the list and detail views
     * can show the score without a separate timeline call.
     */
    private String derivedScore(Event e) {
        List<EventTeam> ordered = e.getTeams().stream()
            .sorted(Comparator.comparingInt((EventTeam t) -> {
                String s = t.getSide();
                if (s == null) return 2;
                return switch (s.toLowerCase()) { case "home" -> 0; case "away" -> 1; default -> 2; };
            }).thenComparing(EventTeam::getId))
            .toList();
        if (ordered.size() < 2) return null;
        long total = 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordered.size(); i++) {
            long goals = matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(
                e.getId(), ordered.get(i).getId(), com.maxtie.enums.MatchEventKind.GOAL);
            total += goals;
            if (i > 0) sb.append('-');
            sb.append(goals);
        }
        return total > 0 ? sb.toString() : null;
    }
}
