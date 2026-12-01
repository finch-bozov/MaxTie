package com.maxtie.entity;

import com.maxtie.enums.InvitationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * An invitation for a player to join an event. The source of truth for the
 * accept/decline flow; a Notification row is created alongside it so the invited
 * player sees it in their bell feed. Unique per (event, invited player).
 */
@Entity
@Table(name = "event_invitations")
@Getter @Setter
public class EventInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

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
