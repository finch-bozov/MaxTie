package com.maxtie.dto.response;

import java.util.List;

/**
 * The match timeline plus score for an event. {@code derivedScore} is computed
 * from logged goals ("home-away"), null when no goals exist. {@code manualResult}
 * is the event's manually set result (if any). Display rule: show manualResult
 * when present, otherwise derivedScore.
 */
public record MatchTimelineResponse(
    String manualResult,
    String derivedScore,
    List<MatchEventResponse> events
) {}
