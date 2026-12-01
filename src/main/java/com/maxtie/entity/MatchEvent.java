package com.maxtie.entity;

import com.maxtie.enums.MatchEventKind;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * A single logged in-match event: a goal, substitution, or card. Typed by
 * {@code kind}. Each participant slot is attributed EITHER to a registered player
 * ({@code primaryPlayer}/{@code secondaryPlayer}) OR to a guest by name snapshot
 * ({@code primaryGuestName}/{@code secondaryGuestName}) — guests are not tracked
 * as their own rows, so the name is copied in at log time.
 *
 * Slot meaning per kind:
 *   GOAL         primary = scorer,      secondary = assist (optional)
 *   SUBSTITUTION primary = player IN,   secondary = player OUT
 *   YELLOW/RED   primary = carded player
 *
 * {@code minute} is optional (null rendered as "-"); the timeline is ordered by
 * insertion (id ascending).
 */
@Entity
@Table(name = "match_events")
@Getter @Setter
public class MatchEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_team_id", nullable = false)
    private EventTeam eventTeam;

    @Column(nullable = false, length = 20)
    @Convert(converter = MatchEventKind.JpaConverter.class)
    private MatchEventKind kind;

    /** Optional minute of occurrence (>= 1 when present). */
    @Column
    private Integer minute;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_player_id")
    private Player primaryPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "secondary_player_id")
    private Player secondaryPlayer;

    @Column(name = "primary_guest_name", length = 100)
    private String primaryGuestName;

    @Column(name = "secondary_guest_name", length = 100)
    private String secondaryGuestName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() { createdAt = OffsetDateTime.now(); }
}
