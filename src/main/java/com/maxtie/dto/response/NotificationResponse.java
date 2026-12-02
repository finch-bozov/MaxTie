package com.maxtie.dto.response;

import com.maxtie.enums.NotificationType;

import java.time.OffsetDateTime;

/**
 * A notification feed row for the bell UI. {@code invitation} is populated for
 * invitation-type notifications so the row can render accept/decline actions.
 */
public record NotificationResponse(
    Long id,
    NotificationType type,
    String message,
    boolean read,
    OffsetDateTime createdAt,
    InvitationResponse invitation,
    TeamInvitationResponse teamInvitation,
    TeamJoinRequestResponse joinRequest
) {}
