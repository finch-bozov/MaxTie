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

    /**
     * Bulk rating rollup for all players at once: rows of
     * [ratedPlayerId, avgRating, ratingCount]. One query instead of two per player.
     */
    @Query("""
        SELECT r.ratedPlayer.id, AVG(r.rating), COUNT(r.rating)
        FROM EventFeedbackRating r
        WHERE r.rating IS NOT NULL
        GROUP BY r.ratedPlayer.id
    """)
    java.util.List<Object[]> ratingSummaryByPlayer();

    /**
     * Per-attribute [attribute name, average value, vote count] over every detailed
     * rating a player has received.
     */
    @Query(value = """
        SELECT a.attribute, AVG(a.value), COUNT(a.value)
        FROM event_feedback_rating_attributes a
        JOIN event_feedback_ratings r ON r.id = a.rating_id
        WHERE r.rated_player_id = :playerId
        GROUP BY a.attribute
    """, nativeQuery = true)
    java.util.List<Object[]> attributeAveragesForPlayer(@Param("playerId") Long playerId);
}
