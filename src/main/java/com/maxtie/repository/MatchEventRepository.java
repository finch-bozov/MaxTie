package com.maxtie.repository;

import com.maxtie.entity.MatchEvent;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.MatchEventKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MatchEventRepository extends JpaRepository<MatchEvent, Long> {

    /** All events for a match, in insertion (timeline) order. */
    List<MatchEvent> findByEvent_IdOrderByIdAsc(Long eventId);

    /** Count goals logged for a specific team in an event (for the derived score). */
    long countByEvent_IdAndEventTeam_IdAndKind(Long eventId, Long eventTeamId, MatchEventKind kind);

    /**
     * Count match events of a given kind attributed to a player in the PRIMARY slot,
     * restricted to finished matches. Covers goals (scorer), yellow/red cards (carded
     * player) and substituted-IN (SUBSTITUTION primary = player in).
     */
    @Query("""
        SELECT COUNT(me) FROM MatchEvent me
        WHERE me.primaryPlayer.id = :playerId
          AND me.kind = :kind
          AND me.event.status = :status
    """)
    long countPrimaryByPlayerAndKind(@Param("playerId") Long playerId,
                                     @Param("kind") MatchEventKind kind,
                                     @Param("status") EventStatus status);

    /**
     * Count match events of a given kind attributed to a player in the SECONDARY slot,
     * restricted to finished matches. Covers assists (GOAL secondary = assist) and
     * substituted-OUT (SUBSTITUTION secondary = player out).
     */
    @Query("""
        SELECT COUNT(me) FROM MatchEvent me
        WHERE me.secondaryPlayer.id = :playerId
          AND me.kind = :kind
          AND me.event.status = :status
    """)
    long countSecondaryByPlayerAndKind(@Param("playerId") Long playerId,
                                       @Param("kind") MatchEventKind kind,
                                       @Param("status") EventStatus status);
}
