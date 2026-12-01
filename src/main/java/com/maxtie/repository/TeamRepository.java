package com.maxtie.repository;

import com.maxtie.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByPlayers_Id(Long playerId);
}
