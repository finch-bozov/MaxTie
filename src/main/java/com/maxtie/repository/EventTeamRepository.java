package com.maxtie.repository;

import com.maxtie.entity.EventTeam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventTeamRepository extends JpaRepository<EventTeam, Long> {
    List<EventTeam> findByEventId(Long eventId);
}
