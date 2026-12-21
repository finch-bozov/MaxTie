package com.maxtie.dto.response;

/**
 * Career stats for a player, aggregated over FINISHED matches only.
 * {@code matchesPlayed} is the number of finished events the player was registered for.
 */
public record PlayerStatsResponse(
    long matchesPlayed,
    long goals,
    long assists,
    long cleanSheets,
    long yellowCards,
    long redCards,
    long subbedIn,
    long subbedOut
) {}
