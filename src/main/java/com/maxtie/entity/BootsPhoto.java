package com.maxtie.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * One archive row per time a player set a football-boots photo. The player's
 * current boots photo lives on {@link Player#getFootballBootsPhoto()}; this is
 * the dated history.
 */
@Entity
@Table(name = "boots_photo_archive")
@Getter @Setter
public class BootsPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(nullable = false)
    private String url;

    @Column(name = "set_at", nullable = false, updatable = false)
    private OffsetDateTime setAt;

    @PrePersist
    void prePersist() {
        if (setAt == null) setAt = OffsetDateTime.now();
    }
}
