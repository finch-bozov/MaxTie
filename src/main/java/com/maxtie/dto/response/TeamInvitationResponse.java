package com.maxtie.dto.response;

import com.maxtie.enums.InvitationStatus;

/** Lightweight view of a team invitation embedded in a notification. */
public record TeamInvitationResponse(
    Long id,
    Long teamId,
    String teamName,
    Long invitedById,
    String invitedByName,
    InvitationStatus status
) {}
