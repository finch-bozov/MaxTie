package com.maxtie.repository;

import com.maxtie.entity.TeamInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {

    Optional<TeamInvitation> findByTeamIdAndInvitedPlayerId(Long teamId, Long invitedPlayerId);
}
