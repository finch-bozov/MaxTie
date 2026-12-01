package com.maxtie.service;

import com.maxtie.dto.request.MatchEventRequest;
import com.maxtie.dto.response.MatchEventResponse;
import com.maxtie.dto.response.MatchTimelineResponse;
import com.maxtie.entity.Event;
import com.maxtie.entity.EventTeam;
import com.maxtie.entity.MatchEvent;
import com.maxtie.entity.Player;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchEventKind;
import com.maxtie.repository.MatchEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Unit tests for {@link MatchEventService}. Pure Mockito — no Spring/DB. */
class MatchEventServiceTest {

    private MatchEventRepository matchEventRepository;
    private EventService eventService;
    private MatchEventService service;

    private final AtomicLong ids = new AtomicLong(1);

    private Player creator;
    private Event event;
    private EventTeam home;
    private EventTeam away;
    private Player alice;
    private Player bob;

    @BeforeEach
    void setUp() {
        matchEventRepository = mock(MatchEventRepository.class);
        eventService = mock(EventService.class);
        PlayerService playerService = mock(PlayerService.class);
        service = new MatchEventService(matchEventRepository, eventService, playerService);

        creator = player(1L, "creator");
        alice = player(2L, "alice");
        bob = player(3L, "bob");

        home = team(10L, "Reds", "home");
        away = team(11L, "Blues", "away");

        event = new Event();
        event.setId(100L);
        event.setStatus(EventStatus.ONGOING);
        event.setDatetime(OffsetDateTime.now().minusMinutes(10)); // started -> ongoing
        event.setPlayers(new HashSet<>(Set.of(alice, bob)));
        event.getTeams().add(home);
        event.getTeams().add(away);

        when(eventService.findOrThrow(100L)).thenReturn(event);
        when(eventService.canManage(event, creator)).thenReturn(true);
        when(matchEventRepository.save(any(MatchEvent.class))).thenAnswer(i -> {
            MatchEvent m = i.getArgument(0);
            if (m.getId() == null) m.setId(ids.getAndIncrement());
            return m;
        });
    }

    private Player player(long id, String name) {
        Player p = new Player();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private EventTeam team(long id, String name, String side) {
        EventTeam t = new EventTeam();
        t.setId(id);
        t.setName(name);
        t.setSide(side);
        return t;
    }

    private MatchEventRequest goal(Long teamId, Long scorerId, Integer minute) {
        return new MatchEventRequest(MatchEventKind.GOAL, teamId, minute, scorerId, null, null, null);
    }

    @Test
    void logsGoalForRegisteredScorer() {
        MatchEventResponse res = service.log(100L, goal(10L, 2L, 12), creator);

        assertThat(res.kind()).isEqualTo(MatchEventKind.GOAL);
        assertThat(res.eventTeamId()).isEqualTo(10L);
        assertThat(res.primaryPlayerId()).isEqualTo(2L);
        assertThat(res.primaryLabel()).isEqualTo("alice");
        assertThat(res.minute()).isEqualTo(12);
        verify(matchEventRepository).save(any(MatchEvent.class));
    }

    @Test
    void logsGoalForGuestScorer() {
        MatchEventRequest req = new MatchEventRequest(
            MatchEventKind.GOAL, 10L, null, null, "Ronaldo (guest)", null, null);

        MatchEventResponse res = service.log(100L, req, creator);

        assertThat(res.primaryPlayerId()).isNull();
        assertThat(res.primaryLabel()).isEqualTo("Ronaldo (guest)");
        assertThat(res.minute()).isNull();
    }

    @Test
    void substitutionRequiresBothSlots() {
        // Only player IN provided, no OUT -> invalid.
        MatchEventRequest req = new MatchEventRequest(
            MatchEventKind.SUBSTITUTION, 10L, null, 2L, null, null, null);

        assertThatThrownBy(() -> service.log(100L, req, creator))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsSamePlayerInBothSubSlots() {
        // alice IN and alice OUT -> invalid.
        MatchEventRequest req = new MatchEventRequest(
            MatchEventKind.SUBSTITUTION, 10L, null, 2L, null, 2L, null);

        assertThatThrownBy(() -> service.log(100L, req, creator))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("both slots");
    }

    @Test
    void rejectsSameScorerAndAssist() {
        // alice scorer and alice assist -> invalid.
        MatchEventRequest req = new MatchEventRequest(
            MatchEventKind.GOAL, 10L, 7, 2L, null, 2L, null);

        assertThatThrownBy(() -> service.log(100L, req, creator))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("both slots");
    }

    @Test
    void rejectsNonManager() {
        Player stranger = player(9L, "stranger");
        when(eventService.canManage(event, stranger)).thenReturn(false);

        assertThatThrownBy(() -> service.log(100L, goal(10L, 2L, 5), stranger))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void rejectsWhenMatchNotStarted() {
        event.setStatus(EventStatus.WILL_BE_PLAYED);
        event.setDatetime(OffsetDateTime.now().plusDays(1)); // future -> will be played

        assertThatThrownBy(() -> service.log(100L, goal(10L, 2L, 5), creator))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsScorerNotInEvent() {
        Player outsider = player(99L, "outsider");
        when(eventService.canManage(event, creator)).thenReturn(true);

        assertThatThrownBy(() -> service.log(100L, goal(10L, 99L, 5), creator))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTeamNotInEvent() {
        assertThatThrownBy(() -> service.log(100L, goal(999L, 2L, 5), creator))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void derivedScoreCountsGoalsHomeFirst() {
        when(matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(100L, 10L, MatchEventKind.GOAL)).thenReturn(2L);
        when(matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(100L, 11L, MatchEventKind.GOAL)).thenReturn(1L);

        String score = service.derivedScore(event);

        assertThat(score).isEqualTo("2-1"); // home (Reds) first
    }

    @Test
    void derivedScoreNullWhenNoGoals() {
        when(matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(eq(100L), any(), eq(MatchEventKind.GOAL)))
            .thenReturn(0L);

        assertThat(service.derivedScore(event)).isNull();
    }

    @Test
    void timelineReturnsManualAndDerivedScore() {
        event.setResult("5-5"); // manual override set
        when(matchEventRepository.findByEvent_IdOrderByIdAsc(100L)).thenReturn(List.of());
        when(matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(100L, 10L, MatchEventKind.GOAL)).thenReturn(1L);
        when(matchEventRepository.countByEvent_IdAndEventTeam_IdAndKind(100L, 11L, MatchEventKind.GOAL)).thenReturn(0L);

        MatchTimelineResponse t = service.timeline(100L);

        assertThat(t.manualResult()).isEqualTo("5-5");
        assertThat(t.derivedScore()).isEqualTo("1-0"); // both coexist; UI prefers manual
        assertThat(t.events()).isEmpty();
    }

    @Test
    void deleteRequiresManager() {
        MatchEvent me = new MatchEvent();
        me.setId(7L);
        me.setEvent(event);
        when(matchEventRepository.findById(7L)).thenReturn(java.util.Optional.of(me));
        Player stranger = player(9L, "stranger");
        when(eventService.canManage(event, stranger)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(7L, stranger))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(matchEventRepository, never()).delete(any());
    }
}
