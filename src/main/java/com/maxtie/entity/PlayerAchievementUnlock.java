package com.maxtie.entity;

import com.maxtie.enums.Achievement;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/** Records when a player first unlocked a given achievement. */
@Entity
@Table(name = "player_achievement_unlocks")
@Getter @Setter
@IdClass(PlayerAchievementUnlock.Id.class)
public class PlayerAchievementUnlock {

    @jakarta.persistence.Id
    @Column(name = "player_id")
    private Long playerId;

    @jakarta.persistence.Id
    @Column(name = "achievement")
    @Enumerated(EnumType.STRING)
    private Achievement achievement;

    @Column(name = "unlocked_at", nullable = false)
    private OffsetDateTime unlockedAt;

    @PrePersist
    void prePersist() {
        if (unlockedAt == null) unlockedAt = OffsetDateTime.now();
    }

    /** Composite key. */
    public static class Id implements java.io.Serializable {
        private Long playerId;
        private Achievement achievement;

        public Id() {}
        public Id(Long playerId, Achievement achievement) {
            this.playerId = playerId;
            this.achievement = achievement;
        }

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Id id)) return false;
            return java.util.Objects.equals(playerId, id.playerId)
                && achievement == id.achievement;
        }
        @Override public int hashCode() { return java.util.Objects.hash(playerId, achievement); }
    }
}
