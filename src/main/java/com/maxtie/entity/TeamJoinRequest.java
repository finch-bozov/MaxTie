package com.maxtie.entity;

import com.maxtie.enums.InvitationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/** A player's request to join a team, reviewed by the team owner/admin. Unique per (team, player). */
@Entity
@Table(name = "team_join_requests")
@Getter @Setter
public class TeamJoinRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false, length = 20)
    @Convert(converter = InvitationStatus.JpaConverter.class)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private OffsetDateTime respondedAt;

    @PrePersist
    void prePersist() { createdAt = OffsetDateTime.now(); }
}
