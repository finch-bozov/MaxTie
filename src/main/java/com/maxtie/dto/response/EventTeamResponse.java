package com.maxtie.dto.response;

import java.util.List;

public record EventTeamResponse(
    Long id,
    String name,
    String side,
    Long teamId,
    List<PlayerResponse> players,
    List<String> guestPlayers
) {}
