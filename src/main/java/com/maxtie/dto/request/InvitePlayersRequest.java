package com.maxtie.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Invite one or more players (by id) to an event. */
public record InvitePlayersRequest(
    @NotEmpty List<Long> playerIds
) {}
