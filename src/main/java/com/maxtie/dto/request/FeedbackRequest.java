package com.maxtie.dto.request;

import com.maxtie.enums.MatchVibe;
import com.maxtie.enums.PlayerAttribute;
import com.maxtie.enums.TeamBalance;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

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
        boolean noShow,
        /** Optional detailed ratings, 1..20 each (validated in the service). Keys are PlayerAttribute names. */
        Map<PlayerAttribute, Short> attributes
    ) {}
}
