package com.maxtie.service;

import com.maxtie.entity.Event;
import com.maxtie.entity.EventInvitation;
import com.maxtie.entity.Player;
import com.maxtie.entity.Team;
import com.maxtie.enums.InvitationStatus;
import com.maxtie.enums.PlayerRole;
import com.maxtie.repository.EventInvitationRepository;
import com.maxtie.service.EventService.EnrollResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link InvitationService}: invite dedupe, team fan-out, and the
 * accept-to-waitlist / accept-to-register behaviour. Pure Mockito — no Spring/DB.
 */
class InvitationServiceTest {

    private EventInvitationRepository invitationRepository;
    private EventService eventService;
    private TeamService teamService;
    private PlayerService playerService;
    private NotificationService notificationService;
    private InvitationService service;

    private final AtomicLong ids = new AtomicLong(1);

    private Player creator;
    private Event event;

    @BeforeEach
    void setUp() {
        invitationRepository = mock(EventInvitationRepository.class);
        eventService = mock(EventService.class);
        teamService = mock(TeamService.class);
        playerService = mock(PlayerService.class);
        notificationService = mock(NotificationService.class);
        service = new InvitationService(
            invitationRepository, eventService, teamService, playerService, notificationService);

        creator = player(1L, "creator");
        event = new Event();
        event.setId(100L);
        event.setLocation("Pitch 1");
        event.setCreatedBy(creator);
        event.setPlayers(new HashSet<>());

        when(eventService.findOrThrow(100L)).thenReturn(event);

        // Default: creator can manage. Unstubbed callers (e.g. strangers) get false.
        when(eventService.canManage(event, creator)).thenReturn(true);

        // save() assigns an id and echoes the entity back.
        when(invitationRepository.save(any(EventInvitation.class))).thenAnswer(i -> {
            EventInvitation e = i.getArgument(0);
            if (e.getId() == null) e.setId(ids.getAndIncrement());
            return e;
        });
    }

    private Player player(long id, String name) {
        Player p = new Player();
        p.setId(id);
        p.setName(name);
        p.setUsername(name);
        p.setRoles(new HashSet<>(Set.of(PlayerRole.PLAYER)));
        return p;
    }

    @Test
    void invitePlayers_createsInvitationAndNotificationForNewInvitee() {
        Player bob = player(2L, "bob");
        when(playerService.findOrThrow(2L)).thenReturn(bob);
        when(invitationRepository.findByEventIdAndInvitedPlayerId(100L, 2L)).thenReturn(Optional.empty());

        int created = service.invitePlayers(100L, List.of(2L), creator);

        assertThat(created).isEqualTo(1);
        verify(invitationRepository).save(argThat(inv ->
            inv.getInvitedPlayer() == bob
            && inv.getStatus() == InvitationStatus.PENDING
            && inv.getEvent() == event));
        verify(notificationService).createInvitationNotification(eq(bob), any(EventInvitation.class), anyString());
    }

    @Test
    void invitePlayers_skipsAlreadyRegisteredPlayer() {
        Player bob = player(2L, "bob");
        event.getPlayers().add(bob);
        when(playerService.findOrThrow(2L)).thenReturn(bob);

        int created = service.invitePlayers(100L, List.of(2L), creator);

        assertThat(created).isZero();
        verify(invitationRepository, never()).save(any());
        verify(notificationService, never()).createInvitationNotification(any(), any(), anyString());
    }

    @Test
    void invitePlayers_skipsPendingInvitation() {
        Player bob = player(2L, "bob");
        when(playerService.findOrThrow(2L)).thenReturn(bob);
        EventInvitation pending = new EventInvitation();
        pending.setId(7L);
        pending.setStatus(InvitationStatus.PENDING);
        when(invitationRepository.findByEventIdAndInvitedPlayerId(100L, 2L)).thenReturn(Optional.of(pending));

        int created = service.invitePlayers(100L, List.of(2L), creator);

        assertThat(created).isZero();
        verify(invitationRepository, never()).save(any());
    }

    @Test
    void invitePlayers_reopensDeclinedInvitation() {
        Player bob = player(2L, "bob");
        when(playerService.findOrThrow(2L)).thenReturn(bob);
        EventInvitation declined = new EventInvitation();
        declined.setId(7L);
        declined.setStatus(InvitationStatus.DECLINED);
        declined.setInvitedPlayer(bob);
        declined.setEvent(event);
        when(invitationRepository.findByEventIdAndInvitedPlayerId(100L, 2L)).thenReturn(Optional.of(declined));

        int created = service.invitePlayers(100L, List.of(2L), creator);

        assertThat(created).isEqualTo(1);
        assertThat(declined.getStatus()).isEqualTo(InvitationStatus.PENDING);
        verify(notificationService).createInvitationNotification(eq(bob), eq(declined), anyString());
    }

    @Test
    void invitePlayers_rejectsNonManager() {
        Player stranger = player(9L, "stranger");
        when(eventService.canManage(event, stranger)).thenReturn(false);

        assertThatThrownBy(() -> service.invitePlayers(100L, List.of(2L), stranger))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void inviteTeam_fansOutToEachMember() {
        Player a = player(2L, "a");
        Player b = player(3L, "b");
        Team team = new Team();
        team.setId(50L);
        team.setPlayers(new HashSet<>(Set.of(a, b)));
        when(teamService.findOrThrow(50L)).thenReturn(team);
        when(playerService.findOrThrow(2L)).thenReturn(a);
        when(playerService.findOrThrow(3L)).thenReturn(b);
        when(invitationRepository.findByEventIdAndInvitedPlayerId(eq(100L), anyLong())).thenReturn(Optional.empty());

        int created = service.inviteTeam(100L, 50L, creator);

        assertThat(created).isEqualTo(2);
        verify(invitationRepository, times(2)).save(any());
        verify(notificationService, times(2)).createInvitationNotification(any(), any(), anyString());
    }

    @Test
    void accept_enrollsViaEventServiceAndMarksAccepted() {
        Player bob = player(2L, "bob");
        EventInvitation inv = new EventInvitation();
        inv.setId(5L);
        inv.setEvent(event);
        inv.setInvitedPlayer(bob);
        inv.setStatus(InvitationStatus.PENDING);
        when(invitationRepository.findById(5L)).thenReturn(Optional.of(inv));
        when(eventService.enrollFromInvitation(100L, bob)).thenReturn(EnrollResult.WAITLISTED);

        EnrollResult result = service.accept(5L, bob);

        assertThat(result).isEqualTo(EnrollResult.WAITLISTED);
        assertThat(inv.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(inv.getRespondedAt()).isNotNull();
        verify(eventService).enrollFromInvitation(100L, bob);
    }

    @Test
    void accept_byWrongUserIsDenied() {
        Player bob = player(2L, "bob");
        Player mallory = player(3L, "mallory");
        EventInvitation inv = new EventInvitation();
        inv.setId(5L);
        inv.setEvent(event);
        inv.setInvitedPlayer(bob);
        inv.setStatus(InvitationStatus.PENDING);
        when(invitationRepository.findById(5L)).thenReturn(Optional.of(inv));

        assertThatThrownBy(() -> service.accept(5L, mallory))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(eventService, never()).enrollFromInvitation(anyLong(), any());
    }

    @Test
    void decline_marksDeclined() {
        Player bob = player(2L, "bob");
        EventInvitation inv = new EventInvitation();
        inv.setId(5L);
        inv.setEvent(event);
        inv.setInvitedPlayer(bob);
        inv.setStatus(InvitationStatus.PENDING);
        when(invitationRepository.findById(5L)).thenReturn(Optional.of(inv));

        service.decline(5L, bob);

        assertThat(inv.getStatus()).isEqualTo(InvitationStatus.DECLINED);
        assertThat(inv.getRespondedAt()).isNotNull();
    }
}
