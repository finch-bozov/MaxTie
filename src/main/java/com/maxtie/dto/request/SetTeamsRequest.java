package com.maxtie.dto.request;

import java.util.List;

/**
 * Desired composition for all teams of an event. Each entry targets an existing
 * event_team by id and specifies its full roster: registered app players (by id)
 * and free-text guest names.
 */
public record SetTeamsRequest(
    List<TeamComposition> teams
) {
    public record TeamComposition(
        Long eventTeamId,
        List<Long> playerIds,
        List<String> guestPlayers
    ) {}
}
