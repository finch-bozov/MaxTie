package com.maxtie.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

/** A player's achievements. Locked ones are included so the UI can grey them out. */
public record AchievementsResponse(
    List<Achievement> achievements
) {
    public record Achievement(
        String key,
        String label,
        String description,
        boolean earned,
        boolean goalkeeping,
        /** When the achievement was first unlocked; null if not earned. */
        OffsetDateTime unlockedAt
    ) {}
}
