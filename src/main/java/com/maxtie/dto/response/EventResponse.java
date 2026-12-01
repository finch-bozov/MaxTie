package com.maxtie.dto.response;

import com.maxtie.enums.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record EventResponse(
    Long id,
    Long parentEventId,
    Long createdById,
    String location,
    String region,
    String mapsLink,
    OffsetDateTime datetime,
    EventStatus status,
    MatchType matchType,
    Short maxPlayers,
    BigDecimal pitchPrice,
    String language,
    RecurrenceType recurrenceType,
    OffsetDateTime recurrenceUntil,
    boolean isOpen,
    boolean waitlistEnabled,
    long waitlistCount,
    String result,
    String derivedResult,
    FeedbackType feedback,
    List<PlayerResponse> players,
    List<PlayerResponse> waitlist,
    List<EventTeamResponse> teams
) {}
