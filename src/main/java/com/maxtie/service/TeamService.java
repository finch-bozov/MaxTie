package com.maxtie.service;

import com.maxtie.dto.response.TeamResponse;
import com.maxtie.entity.Player;
import com.maxtie.entity.Team;
import com.maxtie.enums.PlayerRole;
import com.maxtie.repository.TeamRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final PlayerService playerService;

    public Page<TeamResponse> list(Pageable pageable) {
        return teamRepository.findAll(pageable).map(this::toResponse);
    }

    public TeamResponse get(Long id) {
        return toResponse(findOrThrow(id));
    }

    public TeamResponse create(String name, String logo, Player creator) {
        Team team = new Team();
        team.setName(name);
        team.setLogo(logo);
        team.setCreatedBy(creator);
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse update(Long id, String name, String logo) {
        Team team = findOrThrow(id);
        if (name != null) team.setName(name);
        if (logo != null) team.setLogo(logo);
        return toResponse(teamRepository.save(team));
    }

    public void delete(Long id) {
        teamRepository.delete(findOrThrow(id));
    }

    /** Teams the given player is a member of. */
    public List<TeamResponse> teamsOfPlayer(Long playerId) {
        return teamRepository.findByPlayers_Id(playerId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public TeamResponse addPlayer(Long teamId, Long playerId, Player requester) {
        Team team = findOrThrow(teamId);
        checkManagePermission(team, requester);
        Player player = playerService.findOrThrow(playerId);
        team.getPlayers().add(player);
        return toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse removePlayer(Long teamId, Long playerId, Player requester) {
        Team team = findOrThrow(teamId);
        checkManagePermission(team, requester);
        team.getPlayers().removeIf(p -> p.getId().equals(playerId));
        return toResponse(teamRepository.save(team));
    }

    /**
     * Owner or admin may manage the roster. Teams created before ownership
     * existed (createdBy == null) are editable by any authenticated user.
     */
    private void checkManagePermission(Team team, Player requester) {
        if (team.getCreatedBy() == null) return;
        boolean isOwner = team.getCreatedBy().getId().equals(requester.getId());
        boolean isAdmin = requester.getRoles().contains(PlayerRole.ADMIN);
        if (!isOwner && !isAdmin)
            throw new AccessDeniedException("Only the team owner or an admin can manage this team's players");
    }

    public Team findOrThrow(Long id) {
        return teamRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Team not found: " + id));
    }

    private TeamResponse toResponse(Team t) {
        return new TeamResponse(
            t.getId(),
            t.getName(),
            t.getLogo(),
            t.getCreatedBy() != null ? t.getCreatedBy().getId() : null,
            t.getPlayers().stream().map(playerService::toResponse).toList()
        );
    }
}
