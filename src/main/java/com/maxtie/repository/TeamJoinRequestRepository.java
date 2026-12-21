package com.maxtie.repository;

import com.maxtie.entity.TeamJoinRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeamJoinRequestRepository extends JpaRepository<TeamJoinRequest, Long> {

    Optional<TeamJoinRequest> findByTeamIdAndPlayerId(Long teamId, Long playerId);
}
