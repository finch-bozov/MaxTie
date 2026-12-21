package com.maxtie.repository;

import com.maxtie.entity.EventTeam;
import com.maxtie.enums.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventTeamRepository extends JpaRepository<EventTeam, Long> {
    List<EventTeam> findByEventId(Long eventId);

    /**
     * Finished events a player was a team member of, as rows of
     * [eventId, eventTeamId, result]. Used to compute clean sheets: the caller
     * combines this with per-team goal counts to decide who conceded nothing.
     */
    @Query("""
        SELECT et.event.id, et.id, et.event.result
        FROM EventTeam et
        JOIN et.players p
        WHERE p.id = :playerId AND et.event.status = :status
    """)
    List<Object[]> playerTeamsInEvents(@Param("playerId") Long playerId,
                                       @Param("status") EventStatus status);
}
