package com.maxtie.repository;

import com.maxtie.entity.Event;
import com.maxtie.enums.EventStatus;
import com.maxtie.enums.RecurrenceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.OffsetDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {
    Page<Event> findByStatusAndArchivedAtIsNull(EventStatus status, Pageable pageable);
    Page<Event> findByArchivedAtIsNull(Pageable pageable);
    List<Event> findByRecurrenceTypeNotAndRecurrenceUntilAfterAndStatusNot(
            RecurrenceType recurrenceType,
            OffsetDateTime until,
            EventStatus status
        );
    
        List<Event> findByPlayers_IdAndArchivedAtIsNull(Long playerId);

    /** Count of matches a player was registered for that have a given status (e.g. FINISHED). */
    long countByPlayers_IdAndStatus(Long playerId, EventStatus status);

    /** Bulk: [playerId, matchesPlayed] for all players, for a given status. */
    @org.springframework.data.jpa.repository.Query("""
        SELECT p.id, COUNT(e)
        FROM Event e JOIN e.players p
        WHERE e.status = :status
        GROUP BY p.id
    """)
    List<Object[]> matchesPlayedByPlayer(
        @org.springframework.data.repository.query.Param("status") EventStatus status);

    /**
     * All occurrences belonging to a series identified by its root (parent) event id:
     * the root itself plus every child whose parentEvent is that root.
     */
    List<Event> findByIdOrParentEvent_Id(Long id, Long parentId);

    /**
     * Paginated past occurrences of a series (root + children) whose scheduled time
     * is before {@code before}, excluding the given event. Intended to be called with
     * a Pageable sorted by datetime descending (newest first).
     */
    @org.springframework.data.jpa.repository.Query("""
        SELECT e FROM Event e
        WHERE (e.id = :rootId OR e.parentEvent.id = :rootId)
          AND e.id <> :excludeId
          AND e.datetime < :before
    """)
    Page<Event> findSeriesHistory(
        @org.springframework.data.repository.query.Param("rootId") Long rootId,
        @org.springframework.data.repository.query.Param("excludeId") Long excludeId,
        @org.springframework.data.repository.query.Param("before") OffsetDateTime before,
        Pageable pageable
    );
}
