package com.maxtie.service;

import com.maxtie.entity.Event;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchType;
import com.maxtie.enums.RecurrenceType;
import com.maxtie.repository.EventRepository;
import com.maxtie.repository.EventTeamRepository;
import com.maxtie.repository.EventWaitlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the recurring-event rolling window logic in {@link EventService}.
 * Pure Mockito — no Spring context or database required.
 */
class EventServiceRecurrenceTest {

    private EventRepository eventRepository;
    private EventService service;

    /** In-memory store standing in for the persisted series. */
    private final List<Event> store = new ArrayList<>();
    private final AtomicLong idSeq = new AtomicLong(1);

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        EventTeamRepository eventTeamRepository = mock(EventTeamRepository.class);
        EventWaitlistRepository waitlistRepository = mock(EventWaitlistRepository.class);
        PlayerService playerService = mock(PlayerService.class);
        com.maxtie.repository.MatchEventRepository matchEventRepository = mock(com.maxtie.repository.MatchEventRepository.class);
        service = new EventService(eventRepository, eventTeamRepository, waitlistRepository, playerService, matchEventRepository);

        // save() assigns an id (if absent) and records the entity.
        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event e = inv.getArgument(0);
            if (e.getId() == null) e.setId(idSeq.getAndIncrement());
            if (!store.contains(e)) store.add(e);
            return e;
        });

        // findByIdOrParentEvent_Id returns the root plus any children of that root.
        when(eventRepository.findByIdOrParentEvent_Id(anyLong(), anyLong())).thenAnswer(inv -> {
            Long rootId = inv.getArgument(0);
            List<Event> series = new ArrayList<>();
            for (Event e : store) {
                boolean isRoot = rootId.equals(e.getId());
                boolean isChild = e.getParentEvent() != null && rootId.equals(e.getParentEvent().getId());
                if (isRoot || isChild) series.add(e);
            }
            return series;
        });
    }

    private Event weeklyRoot(OffsetDateTime start, OffsetDateTime until) {
        Event root = new Event();
        root.setId(idSeq.getAndIncrement());
        root.setLocation("Pitch 1");
        root.setDatetime(start);
        root.setMatchType(MatchType.SIX_V_SIX);
        root.setMaxPlayers((short) 12);
        root.setRecurrenceType(RecurrenceType.WEEKLY);
        root.setRecurrenceUntil(until);
        root.setStatus(EventStatus.WILL_BE_PLAYED);
        store.add(root);
        return root;
    }

    @Test
    void create_generatesWindowOfTwoActiveOccurrences() {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        Event root = weeklyRoot(start, start.plusMonths(6));

        service.ensureSeriesWindow(root);

        // Root (A) + one generated child (B) == 2 active occurrences.
        assertThat(store).hasSize(2);
        long active = store.stream()
            .filter(e -> e.getStatus() == EventStatus.WILL_BE_PLAYED || e.getStatus() == EventStatus.ONGOING)
            .count();
        assertThat(active).isEqualTo(2);

        Event child = store.stream().filter(e -> e.getParentEvent() != null).findFirst().orElseThrow();
        assertThat(child.getParentEvent()).isSameAs(root);
        assertThat(child.getDatetime()).isEqualTo(start.plusWeeks(1));
    }

    @Test
    void finishingA_topsWindowUpToBandC() {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        Event root = weeklyRoot(start, start.plusMonths(6));

        // Initial window: A (root) + B.
        service.ensureSeriesWindow(root);
        assertThat(store).hasSize(2);

        // A finishes.
        root.setStatus(EventStatus.FINISHED);

        // Topping up the window should create C so B + C are active again.
        service.ensureSeriesWindow(root);

        long active = store.stream()
            .filter(e -> e.getStatus() == EventStatus.WILL_BE_PLAYED || e.getStatus() == EventStatus.ONGOING)
            .count();
        assertThat(active).isEqualTo(2);
        assertThat(store).hasSize(3);

        // Latest occurrence (C) is two weeks after the start.
        OffsetDateTime latest = store.stream().map(Event::getDatetime).max(OffsetDateTime::compareTo).orElseThrow();
        assertThat(latest).isEqualTo(start.plusWeeks(2));
    }

    @Test
    void doesNotGenerateBeyondRecurrenceUntil() {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        // Only room for the root occurrence before the series ends.
        Event root = weeklyRoot(start, start.plusDays(3));

        service.ensureSeriesWindow(root);

        // No child can be scheduled a week out because that exceeds recurrenceUntil.
        assertThat(store).hasSize(1);
    }

    @Test
    void nonRecurringEventProducesNoOccurrences() {
        Event root = new Event();
        root.setId(idSeq.getAndIncrement());
        root.setDatetime(OffsetDateTime.now().plusDays(1));
        root.setRecurrenceType(RecurrenceType.NONE);
        root.setStatus(EventStatus.WILL_BE_PLAYED);
        store.add(root);

        service.ensureSeriesWindow(root);

        verify(eventRepository, never()).save(any());
        assertThat(store).hasSize(1);
    }

    @Test
    void isIdempotent_secondCallAddsNothing() {
        OffsetDateTime start = OffsetDateTime.now().plusDays(1);
        Event root = weeklyRoot(start, start.plusMonths(6));

        service.ensureSeriesWindow(root);
        int afterFirst = store.size();
        service.ensureSeriesWindow(root);

        assertThat(store).hasSize(afterFirst);
    }
}
