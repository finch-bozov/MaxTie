package com.maxtie.dto.response;

import java.util.List;
import java.util.Map;

/**
 * Aggregate summary of all feedback submitted for an event. Visible to the event
 * creator/admin only. Individual submissions are not exposed — only rolled-up
 * counts, averages, and distributions.
 */
public record FeedbackAggregateResponse(
    long registeredPlayers,
    long responseCount,
    Double averageMatchRating,          // 1..5, null if no responses
    Double wouldPlayAgainPct,           // 0..100, null if no responses
    Map<String, Long> matchVibeCounts,  // label -> count
    Map<String, Long> teamBalanceCounts,// label -> count
    List<MvpTally> mvpLeaderboard,      // most-voted first
    List<PlayerRatingSummary> playerRatings
) {
    /** How many MVP votes a player received in this event. */
    public record MvpTally(Long playerId, String playerName, long votes) {}

    /** Per-player rollup of the 1-10 ratings and no-show flags they received. */
    public record PlayerRatingSummary(
        Long playerId,
        String playerName,
        Double averageRating,   // null if they received no numeric ratings
        long ratingCount,
        long noShowCount
    ) {}
}
