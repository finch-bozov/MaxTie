package com.maxtie.repository;

import com.maxtie.entity.EventFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EventFeedbackRepository extends JpaRepository<EventFeedback, Long> {

    Optional<EventFeedback> findByEvent_IdAndPlayer_Id(Long eventId, Long playerId);

    /** IDs of events for which the given player has already submitted feedback. */
    @Query("SELECT f.event.id FROM EventFeedback f WHERE f.player.id = :playerId")
    java.util.List<Long> findEventIdsByPlayerId(@Param("playerId") Long playerId);

    /** All feedback submitted for an event (used for the aggregate summary). */
    java.util.List<EventFeedback> findByEvent_Id(Long eventId);

    /** Average of all 1-10 ratings given to a player across all feedback (anonymized). */
    @Query("""
        SELECT AVG(r.rating) FROM EventFeedbackRating r
        WHERE r.ratedPlayer.id = :playerId AND r.rating IS NOT NULL
    """)
    Double averageRatingForPlayer(@Param("playerId") Long playerId);

    @Query("""
        SELECT COUNT(r) FROM EventFeedbackRating r
        WHERE r.ratedPlayer.id = :playerId AND r.rating IS NOT NULL
    """)
    long ratingCountForPlayer(@Param("playerId") Long playerId);
}
