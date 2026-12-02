package com.maxtie.entity;

import com.maxtie.enums.InvitationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/** An invitation for a player to join a team. Unique per (team, invited player). */
@Entity
@Table(name = "team_invitations")
@Getter @Setter
public class TeamInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_player_id", nullable = false)
    private Player invitedPlayer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by_player_id")
    private Player invitedBy;

    @Column(nullable = false, length = 20)
    @Convert(converter = InvitationStatus.JpaConverter.class)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private OffsetDateTime respondedAt;

    @PrePersist
    void prePersist() { createdAt = OffsetDateTime.now(); }
}
