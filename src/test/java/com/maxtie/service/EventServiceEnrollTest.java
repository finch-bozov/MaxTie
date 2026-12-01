package com.maxtie.service;

import com.maxtie.entity.Event;
import com.maxtie.entity.EventTeam;
import com.maxtie.entity.EventWaitlist;
import com.maxtie.entity.Player;
import com.maxtie.enums.MatchType;
import com.maxtie.repository.EventRepository;
import com.maxtie.repository.EventTeamRepository;
import com.maxtie.repository.EventWaitlistRepository;
import com.maxtie.service.EventService.EnrollResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link EventService#enrollFromInvitation}: option (ii) — register
 * directly when a slot is free, otherwise waitlist. Pure Mockito — no Spring/DB.
 */
class EventServiceEnrollTest {

    private EventRepository eventRepository;
    private EventWaitlistRepository waitlistRepository;
    private EventService service;

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        EventTeamRepository eventTeamRepository = mock(EventTeamRepository.class);
        waitlistRepository = mock(EventWaitlistRepository.class);
        PlayerService playerService = mock(PlayerService.class);
        com.maxtie.repository.MatchEventRepository matchEventRepository = mock(com.maxtie.repository.MatchEventRepository.class);
        service = new EventService(eventRepository, eventTeamRepository, waitlistRepository, playerService, matchEventRepository);
        when(eventRepository.save(any(Event.class))).thenAnswer(i -> i.getArgument(0));
        when(waitlistRepository.save(any(EventWaitlist.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Player player(long id) {
        Player p = new Player();
        p.setId(id);
        p.setName("p" + id);
        return p;
    }

    private Event eventWithCapacity(short max, int currentPlayers) {
        Event e = new Event();
        e.setId(1L);
        e.setMaxPlayers(max);
        e.setMatchType(MatchType.SIX_V_SIX);
        e.setPlayers(new HashSet<>());
        for (int i = 0; i < currentPlayers; i++) e.getPlayers().add(player(1000 + i));
        // Two empty teams so assignToTeam has somewhere to place a registrant.
        EventTeam a = new EventTeam(); a.setName("A"); a.setSide("home"); a.setPlayers(new HashSet<>());
        EventTeam b = new EventTeam(); b.setName("B"); b.setSide("away"); b.setPlayers(new HashSet<>());
        e.getTeams().add(a);
        e.getTeams().add(b);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(e));
        return e;
    }

    @Test
    void enrollRegistersDirectlyWhenSlotFree() {
        Event e = eventWithCapacity((short) 12, 11); // 11/12 -> one free slot
        Player bob = player(2L);
        when(waitlistRepository.existsByEventIdAndPlayerId(1L, 2L)).thenReturn(false);

        EnrollResult result = service.enrollFromInvitation(1L, bob);

        assertThat(result).isEqualTo(EnrollResult.REGISTERED);
        assertThat(e.getPlayers()).contains(bob);
        verify(waitlistRepository, never()).save(any());
    }

    @Test
    void enrollWaitlistsWhenFull() {
        Event e = eventWithCapacity((short) 12, 12); // 12/12 -> full
        Player bob = player(2L);
        when(waitlistRepository.existsByEventIdAndPlayerId(1L, 2L)).thenReturn(false);

        EnrollResult result = service.enrollFromInvitation(1L, bob);

        assertThat(result).isEqualTo(EnrollResult.WAITLISTED);
        assertThat(e.getPlayers()).doesNotContain(bob);
        verify(waitlistRepository).save(any(EventWaitlist.class));
    }

    @Test
    void enrollIsNoOpWhenAlreadyRegistered() {
        Event e = eventWithCapacity((short) 12, 1);
        Player bob = player(2L);
        e.getPlayers().add(bob);

        EnrollResult result = service.enrollFromInvitation(1L, bob);

        assertThat(result).isEqualTo(EnrollResult.ALREADY_IN);
        verify(waitlistRepository, never()).save(any());
    }

    @Test
    void enrollIsNoOpWhenAlreadyWaitlisted() {
        eventWithCapacity((short) 12, 12);
        Player bob = player(2L);
        when(waitlistRepository.existsByEventIdAndPlayerId(1L, 2L)).thenReturn(true);

        EnrollResult result = service.enrollFromInvitation(1L, bob);

        assertThat(result).isEqualTo(EnrollResult.ALREADY_IN);
        verify(waitlistRepository, never()).save(any());
    }
}
