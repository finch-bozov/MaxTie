package com.maxtie.service;

import com.maxtie.dto.response.InvitationResponse;
import com.maxtie.dto.response.NotificationResponse;
import com.maxtie.dto.response.TeamInvitationResponse;
import com.maxtie.entity.TeamInvitation;
import com.maxtie.entity.TeamJoinRequest;
import com.maxtie.dto.response.TeamJoinRequestResponse;
import com.maxtie.entity.EventInvitation;
import com.maxtie.entity.Notification;
import com.maxtie.entity.Player;
import com.maxtie.enums.NotificationType;
import com.maxtie.repository.NotificationRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /** Create a notification linked to an invitation and persist it. */
    @Transactional
    public Notification createInvitationNotification(Player recipient, EventInvitation invitation, String message) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(NotificationType.EVENT_INVITATION);
        n.setInvitation(invitation);
        n.setMessage(message);
        return notificationRepository.save(n);
    }

    /** Create a notification linked to a team invitation and persist it. */
    @Transactional
    public Notification createTeamInvitationNotification(Player recipient, TeamInvitation invitation, String message) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(NotificationType.TEAM_INVITATION);
        n.setTeamInvitation(invitation);
        n.setMessage(message);
        return notificationRepository.save(n);
    }

    /** Create a notification linked to a team join request and persist it. */
    @Transactional
    public Notification createJoinResultNotification(Player recipient, TeamJoinRequest request, String message) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(NotificationType.TEAM_JOIN_RESULT);
        n.setJoinRequest(request);
        n.setMessage(message);
        return notificationRepository.save(n);
    }

    @Transactional
    public Notification createJoinRequestNotification(Player recipient, TeamJoinRequest request, String message) {
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(NotificationType.TEAM_JOIN_REQUEST);
        n.setJoinRequest(request);
        n.setMessage(message);
        return notificationRepository.save(n);
    }

    /** The recipient's feed, newest first, paginated. */
    public Page<NotificationResponse> list(Player recipient, Pageable pageable) {
        return notificationRepository
            .findByRecipientIdOrderByCreatedAtDesc(recipient.getId(), pageable)
            .map(this::toResponse);
    }

    public long unreadCount(Player recipient) {
        return notificationRepository.countByRecipientIdAndReadFlagFalse(recipient.getId());
    }

    @Transactional
    public void markRead(Long id, Player recipient) {
        Notification n = notificationRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Notification not found: " + id));
        if (!n.getRecipient().getId().equals(recipient.getId()))
            throw new AccessDeniedException("Not your notification");
        n.setReadFlag(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(Player recipient) {
        notificationRepository.markAllRead(recipient.getId());
    }

    public NotificationResponse toResponse(Notification n) {
        InvitationResponse inv = null;
        EventInvitation i = n.getInvitation();
        if (i != null) {
            inv = new InvitationResponse(
                i.getId(),
                i.getEvent().getId(),
                i.getEvent().getLocation(),
                i.getEvent().getDatetime(),
                i.getInvitedBy() != null ? i.getInvitedBy().getId() : null,
                i.getInvitedBy() != null ? i.getInvitedBy().getName() : null,
                i.getStatus()
            );
        }
        TeamInvitationResponse teamInv = null;
        TeamInvitation t = n.getTeamInvitation();
        if (t != null) {
            teamInv = new TeamInvitationResponse(
                t.getId(),
                t.getTeam().getId(),
                t.getTeam().getName(),
                t.getInvitedBy() != null ? t.getInvitedBy().getId() : null,
                t.getInvitedBy() != null ? t.getInvitedBy().getName() : null,
                t.getStatus()
            );
        }
        TeamJoinRequestResponse joinReq = null;
        TeamJoinRequest r = n.getJoinRequest();
        if (r != null) {
            joinReq = new TeamJoinRequestResponse(
                r.getId(), r.getTeam().getId(), r.getTeam().getName(),
                r.getPlayer().getId(), r.getPlayer().getName(), r.getStatus());
        }
        return new NotificationResponse(
            n.getId(), n.getType(), n.getMessage(), n.isReadFlag(), n.getCreatedAt(), inv, teamInv, joinReq
        );
    }
}
