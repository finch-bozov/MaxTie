package com.maxtie.dto.response;

import com.maxtie.enums.MatchEventKind;

/**
 * A logged match event for the timeline. Each slot carries a player id + name
 * when attributed to a registered player, or just a guest name otherwise.
 * {@code primaryLabel}/{@code secondaryLabel} are pre-resolved display names so
 * the UI can render the timeline without extra lookups.
 */
public record MatchEventResponse(
    Long id,
    MatchEventKind kind,
    Long eventTeamId,
    String eventTeamName,
    Integer minute,
    Long primaryPlayerId,
    String primaryLabel,
    Long secondaryPlayerId,
    String secondaryLabel
) {}
