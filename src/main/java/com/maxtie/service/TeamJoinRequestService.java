package com.maxtie.service;

import com.maxtie.entity.Player;
import com.maxtie.entity.Team;
import com.maxtie.entity.TeamJoinRequest;
import com.maxtie.enums.InvitationStatus;
import com.maxtie.repository.TeamJoinRequestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/** A player asks to join a team that is open for applications; the owner/admin decides. */
@Service
@RequiredArgsConstructor
public class TeamJoinRequestService {

    private final TeamJoinRequestRepository requestRepository;
    private final TeamService teamService;
    private final NotificationService notificationService;

    @Transactional
    public void request(Long teamId, Player requester) {
        Team team = teamService.findOrThrow(teamId);
        if (!team.isOpenForApplications())
            throw new IllegalStateException("This team is not open for applications");
        if (team.getPlayers().stream().anyMatch(p -> p.getId().equals(requester.getId())))
            throw new IllegalStateException("You are already in this team");
        if (team.getCreatedBy() == null)
            throw new IllegalStateException("This team has no owner to review your request");

        TeamJoinRequest req = requestRepository
            .findByTeamIdAndPlayerId(teamId, requester.getId()).orElse(null);
        if (req != null) {
            if (req.getStatus() == InvitationStatus.PENDING)
                throw new IllegalStateException("You have already requested to join this team");
            req.setStatus(InvitationStatus.PENDING);
            req.setRespondedAt(null);
        } else {
            req = new TeamJoinRequest();
            req.setTeam(team);
            req.setPlayer(requester);
        }
        req = requestRepository.save(req);

        notificationService.createJoinRequestNotification(
            team.getCreatedBy(), req, requester.getName() + " wants to join your team " + team.getName());
    }

    /** Accept (owner/admin only): adds the player to the team. */
    @Transactional
    public void accept(Long id, Player actor) {
        TeamJoinRequest req = findManaged(id, actor);
        if (req.getStatus() == InvitationStatus.DECLINED)
            throw new IllegalStateException("This request was already declined");
        if (req.getStatus() == InvitationStatus.PENDING) {
            Team team = req.getTeam();
            if (team.getPlayers().stream().noneMatch(p -> p.getId().equals(req.getPlayer().getId())))
                teamService.addMember(team, req.getPlayer());
            req.setStatus(InvitationStatus.ACCEPTED);
            req.setRespondedAt(OffsetDateTime.now());
            requestRepository.save(req);
            notificationService.createJoinResultNotification(req.getPlayer(), req,
                "Your request to join " + team.getName() + " was accepted");
        }
    }

    @Transactional
    public void decline(Long id, Player actor) {
        TeamJoinRequest req = findManaged(id, actor);
        if (req.getStatus() == InvitationStatus.ACCEPTED)
            throw new IllegalStateException("This request was already accepted");
        if (req.getStatus() == InvitationStatus.DECLINED) return;
        req.setStatus(InvitationStatus.DECLINED);
        req.setRespondedAt(OffsetDateTime.now());
        requestRepository.save(req);
        notificationService.createJoinResultNotification(req.getPlayer(), req,
            "Your request to join " + req.getTeam().getName() + " was declined");
    }

    private TeamJoinRequest findManaged(Long id, Player actor) {
        TeamJoinRequest req = requestRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Request not found: " + id));
        teamService.checkManagePermission(req.getTeam(), actor);
        return req;
    }
}
