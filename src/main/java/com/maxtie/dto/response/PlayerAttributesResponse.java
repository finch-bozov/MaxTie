package com.maxtie.dto.response;

import java.util.List;

/**
 * A player's detailed attributes (average of all 1..20 ratings received) and the
 * derived overall (0..100). {@code overall} is null until at least one attribute is rated.
 */
public record PlayerAttributesResponse(
    Integer overall,
    /** Goalkeeping rating (0..100) for GK players; null for outfielders. */
    Integer gkRating,
    List<Group> groups
) {
    public record Group(String category, List<Attribute> attributes) {}

    /** {@code value} is null when nobody has rated this attribute yet; {@code votes} is the rating count. */
    public record Attribute(String key, String label, Double value, long votes) {}
}
