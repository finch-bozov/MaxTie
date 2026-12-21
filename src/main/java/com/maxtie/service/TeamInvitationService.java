package com.maxtie.service;

import com.maxtie.dto.response.TeamResponse;
import com.maxtie.entity.Player;
import com.maxtie.entity.Team;
import com.maxtie.entity.TeamInvitation;
import com.maxtie.enums.InvitationStatus;
import com.maxtie.repository.TeamInvitationRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Team invitations: a team owner/admin invites players to THAT team only; the invited
 * player accepts or declines. If the invitee is already on other teams, only the
 * invitee decides whether to leave them or stay on all.
 */
@Service
@RequiredArgsConstructor
public class TeamInvitationService {

    /** Outcome of an accept call. {@code otherTeams} is only set for NEEDS_DECISION. */
    public record AcceptResult(String result, List<TeamResponse> otherTeams) {}

    private final TeamInvitationRepository invitationRepository;
    private final TeamService teamService;
    private final PlayerService playerService;
    private final NotificationService notificationService;

    /** Invite players to a team (owner/admin only). Returns how many invitations were created. */
    @Transactional
    public int invitePlayers(Long teamId, List<Long> playerIds, Player requester) {
        Team team = teamService.findOrThrow(teamId);
        teamService.checkManagePermission(team, requester);
        if (playerIds.contains(requester.getId()))
            throw new IllegalArgumentException("You cannot invite yourself");

        int created = 0;
        for (Long playerId : playerIds) {
            if (inviteOne(team, playerId, requester)) created++;
        }
        return created;
    }

    private boolean inviteOne(Team team, Long playerId, Player requester) {
        Player invitee = playerService.findOrThrow(playerId);

        if (team.getPlayers().stream().anyMatch(p -> p.getId().equals(playerId))) return false;

        TeamInvitation invitation = invitationRepository
            .findByTeamIdAndInvitedPlayerId(team.getId(), playerId)
            .orElse(null);

        if (invitation != null) {
            // Still waiting for an answer -> nothing to do.
            if (invitation.getStatus() == InvitationStatus.PENDING) return false;
            // Declined, or accepted but the player has since left -> re-open.
            invitation.setStatus(InvitationStatus.PENDING);
            invitation.setInvitedBy(requester);
            invitation.setRespondedAt(null);
        } else {
            invitation = new TeamInvitation();
            invitation.setTeam(team);
            invitation.setInvitedPlayer(invitee);
            invitation.setInvitedBy(requester);
            invitation.setStatus(InvitationStatus.PENDING);
        }
        invitation = invitationRepository.save(invitation);

        notificationService.createTeamInvitationNotification(
            invitee, invitation, requester.getName() + " invited you to join the team " + team.getName());
        return true;
    }

    /**
     * Accept an invitation (invited player only). If the player is on other teams and
     * has not chosen yet ({@code leaveOtherTeams == null}), nothing changes and
     * NEEDS_DECISION is returned with those teams; the client then asks the player and
     * calls again with their choice.
     */
    @Transactional
    public AcceptResult accept(Long invitationId, Boolean leaveOtherTeams, Player actor) {
        TeamInvitation invitation = findOwned(invitationId, actor);
        if (invitation.getStatus() == InvitationStatus.ACCEPTED)
            return new AcceptResult("ALREADY_IN", List.of());
        if (invitation.getStatus() == InvitationStatus.DECLINED)
            throw new IllegalStateException("This invitation was already declined");

        Team team = invitation.getTeam();
        boolean alreadyMember = team.getPlayers().stream().anyMatch(p -> p.getId().equals(actor.getId()));

        if (!alreadyMember) {
            List<TeamResponse> otherTeams = teamService.teamsOfPlayer(actor.getId()).stream()
                .filter(t -> !t.id().equals(team.getId()))
                .toList();

            if (!otherTeams.isEmpty() && leaveOtherTeams == null)
                return new AcceptResult("NEEDS_DECISION", otherTeams);

            if (!otherTeams.isEmpty() && leaveOtherTeams)
                otherTeams.forEach(t -> teamService.removeMember(t.id(), actor.getId()));

            teamService.addMember(team, actor);
        }

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(OffsetDateTime.now());
        invitationRepository.save(invitation);
        return new AcceptResult("JOINED", List.of());
    }

    @Transactional
    public void decline(Long invitationId, Player actor) {
        TeamInvitation invitation = findOwned(invitationId, actor);
        if (invitation.getStatus() == InvitationStatus.ACCEPTED)
            throw new IllegalStateException("This invitation was already accepted");
        invitation.setStatus(InvitationStatus.DECLINED);
        invitation.setRespondedAt(OffsetDateTime.now());
        invitationRepository.save(invitation);
    }

    private TeamInvitation findOwned(Long invitationId, Player actor) {
        TeamInvitation invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new EntityNotFoundException("Invitation not found: " + invitationId));
        if (!invitation.getInvitedPlayer().getId().equals(actor.getId()))
            throw new AccessDeniedException("This invitation is not addressed to you");
        return invitation;
    }
}
