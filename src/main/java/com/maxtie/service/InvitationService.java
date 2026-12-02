package com.maxtie.service;

import com.maxtie.entity.Event;
import com.maxtie.entity.EventInvitation;
import com.maxtie.entity.Notification;
import com.maxtie.entity.Player;
import com.maxtie.entity.Team;
import com.maxtie.enums.InvitationStatus;
import com.maxtie.repository.EventInvitationRepository;
import com.maxtie.service.EventService.EnrollResult;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private final EventInvitationRepository invitationRepository;
    private final EventService eventService;
    private final TeamService teamService;
    private final PlayerService playerService;
    private final NotificationService notificationService;

    /**
     * Invite a set of players to an event (creator/admin only). Skips players who
     * are already registered or already have a pending/accepted invitation.
     * Returns the number of invitations actually created.
     */
    @Transactional
    public int invitePlayers(Long eventId, List<Long> playerIds, Player requester) {
        Event event = eventService.findOrThrow(eventId);
        if (!eventService.canManage(event, requester))
            throw new AccessDeniedException("Only the event creator or an admin can invite players");
        if (playerIds.contains(requester.getId()))
            throw new IllegalArgumentException("You cannot invite yourself");

        int created = 0;
        for (Long playerId : playerIds) {
            if (inviteOne(event, playerId, requester)) created++;
        }
        return created;
    }

    /**
     * Invite every member of a team individually (creator/admin only). Each member
     * gets their own invitation; members already registered or already invited are
     * skipped. Returns the number of invitations actually created.
     */
    @Transactional
    public int inviteTeam(Long eventId, Long teamId, Player requester) {
        Event event = eventService.findOrThrow(eventId);
        if (!eventService.canManage(event, requester))
            throw new AccessDeniedException("Only the event creator or an admin can invite players");

        Team team = teamService.findOrThrow(teamId);
        int created = 0;
        for (Player member : team.getPlayers()) {
            if (member.getId().equals(requester.getId())) continue; // never invite yourself
            if (inviteOne(event, member.getId(), requester)) created++;
        }
        return created;
    }

    /**
     * Create a single invitation + notification if the player is not already in the
     * event and has no active (pending/accepted) invitation. Returns true when an
     * invitation was created. A previously declined invitation is re-opened.
     */
    private boolean inviteOne(Event event, Long playerId, Player requester) {
        Player invitee = playerService.findOrThrow(playerId);

        // Already in the event (registered) -> nothing to do.
        if (event.getPlayers().stream().anyMatch(p -> p.getId().equals(playerId))) {
            return false;
        }

        EventInvitation existing = invitationRepository
            .findByEventIdAndInvitedPlayerId(event.getId(), playerId)
            .orElse(null);

        if (existing != null) {
            // Re-open a declined invite; skip if still pending or already accepted.
            if (existing.getStatus() == InvitationStatus.DECLINED) {
                existing.setStatus(InvitationStatus.PENDING);
                existing.setInvitedBy(requester);
                existing.setRespondedAt(null);
                EventInvitation saved = invitationRepository.save(existing);
                notificationService.createInvitationNotification(
                    invitee, saved, invitationMessage(event, requester));
                return true;
            }
            return false;
        }

        EventInvitation invitation = new EventInvitation();
        invitation.setEvent(event);
        invitation.setInvitedPlayer(invitee);
        invitation.setInvitedBy(requester);
        invitation.setStatus(InvitationStatus.PENDING);
        EventInvitation saved = invitationRepository.save(invitation);

        notificationService.createInvitationNotification(
            invitee, saved, invitationMessage(event, requester));
        return true;
    }

    private String invitationMessage(Event event, Player requester) {
        String who = requester != null ? requester.getName() : "Someone";
        return who + " invited you to the match at " + event.getLocation();
    }

    /**
     * Accept an invitation: enroll the invited player into the event (register if a
     * slot is free, otherwise waitlist). Only the invited player may accept.
     */
    @Transactional
    public EnrollResult accept(Long invitationId, Player actor) {
        EventInvitation invitation = findOwned(invitationId, actor);
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            return EnrollResult.ALREADY_IN;
        }
        if (invitation.getStatus() == InvitationStatus.DECLINED) {
            throw new IllegalStateException("This invitation was already declined");
        }

        EnrollResult result = eventService.enrollFromInvitation(
            invitation.getEvent().getId(), invitation.getInvitedPlayer());

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(OffsetDateTime.now());
        invitationRepository.save(invitation);
        return result;
    }

    /** Decline an invitation. Only the invited player may decline. */
    @Transactional
    public void decline(Long invitationId, Player actor) {
        EventInvitation invitation = findOwned(invitationId, actor);
        if (invitation.getStatus() == InvitationStatus.ACCEPTED) {
            throw new IllegalStateException("This invitation was already accepted");
        }
        invitation.setStatus(InvitationStatus.DECLINED);
        invitation.setRespondedAt(OffsetDateTime.now());
        invitationRepository.save(invitation);
    }

    private EventInvitation findOwned(Long invitationId, Player actor) {
        EventInvitation invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new EntityNotFoundException("Invitation not found: " + invitationId));
        if (!invitation.getInvitedPlayer().getId().equals(actor.getId()))
            throw new AccessDeniedException("This invitation is not addressed to you");
        return invitation;
    }
}
