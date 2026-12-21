package com.maxtie.dto.response;

import com.maxtie.enums.InvitationStatus;

/** Lightweight view of a team join request embedded in a notification. */
public record TeamJoinRequestResponse(
    Long id,
    Long teamId,
    String teamName,
    Long playerId,
    String playerName,
    InvitationStatus status
) {}
