package com.maxtie.dto.request;

import com.maxtie.enums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record EventRequest(
    @NotBlank String location,
    @NotNull OffsetDateTime datetime,
    @NotNull MatchType matchType,
    @NotNull Short maxPlayers,
    String region,
    String mapsLink,
    BigDecimal pitchPrice,
    String language,
    RecurrenceType recurrenceType,
    OffsetDateTime recurrenceUntil,
    boolean isOpen,
    boolean waitlistEnabled
) {}
