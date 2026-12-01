package com.maxtie.dto.request;

import com.maxtie.enums.MatchEventKind;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Log a match event. {@code eventTeamId} is the side the event is for. Each slot
 * is attributed by EITHER a player id OR a guest name (not both). Slots by kind:
 *   GOAL         primary = scorer,     secondary = assist (optional)
 *   SUBSTITUTION primary = player IN,  secondary = player OUT
 *   YELLOW/RED   primary = carded player
 */
public record MatchEventRequest(
    @NotNull MatchEventKind kind,
    @NotNull Long eventTeamId,
    @Min(1) Integer minute,
    Long primaryPlayerId,
    String primaryGuestName,
    Long secondaryPlayerId,
    String secondaryGuestName
) {}
