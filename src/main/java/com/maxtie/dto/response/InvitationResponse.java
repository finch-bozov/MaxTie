package com.maxtie.dto.response;

import com.maxtie.enums.InvitationStatus;

import java.time.OffsetDateTime;

/** Lightweight view of an invitation embedded in a notification. */
public record InvitationResponse(
    Long id,
    Long eventId,
    String eventLocation,
    OffsetDateTime eventDatetime,
    Long invitedById,
    String invitedByName,
    InvitationStatus status
) {}
