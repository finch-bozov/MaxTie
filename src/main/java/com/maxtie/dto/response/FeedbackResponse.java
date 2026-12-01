package com.maxtie.dto.response;

import com.maxtie.enums.MatchVibe;
import com.maxtie.enums.TeamBalance;

import java.util.List;

public record FeedbackResponse(
    Long id,
    Long eventId,
    Long playerId,
    MatchVibe matchVibe,
    TeamBalance teamBalance,
    Short matchRating,
    boolean wouldPlayAgain,
    Long mvpPlayerId,
    List<PlayerRatingOutput> ratings
) {
    public record PlayerRatingOutput(
        Long playerId,
        String playerName,
        Short rating,
        boolean noShow
    ) {}
}
