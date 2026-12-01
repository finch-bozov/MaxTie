package com.maxtie.dto.request;

import com.maxtie.enums.MatchVibe;
import com.maxtie.enums.TeamBalance;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Submit or update match feedback (upsert, one per event per player). */
public record FeedbackRequest(
    @NotNull MatchVibe matchVibe,
    @NotNull TeamBalance teamBalance,
    @NotNull @Min(1) @Max(5) Short matchRating,
    boolean wouldPlayAgain,
    Long mvpPlayerId,
    List<PlayerRatingInput> ratings
) {
    public record PlayerRatingInput(
        @NotNull Long playerId,
        @Min(1) @Max(10) Short rating,
        boolean noShow
    ) {}
}
