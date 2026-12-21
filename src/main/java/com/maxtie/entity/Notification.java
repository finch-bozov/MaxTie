package com.maxtie.entity;

import com.maxtie.enums.NotificationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * A per-recipient notification feed row. Generic by design: {@code type} classifies
 * it and {@code invitation} links the actionable source when the type is an
 * invitation (so the bell can render accept/decline). Marked read when the user
 * acts on or dismisses it.
 */
@Entity
@Table(name = "notifications")
@Getter @Setter
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_player_id", nullable = false)
    private Player recipient;

    @Column(nullable = false, length = 40)
    @Convert(converter = NotificationType.JpaConverter.class)
    private NotificationType type;

    @Column(nullable = false, length = 255)
    private String message;

    /** The invitation this notification is about, when applicable. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invitation_id")
    private EventInvitation invitation;

    /** The team invitation this notification is about, when applicable. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_invitation_id")
    private TeamInvitation teamInvitation;

    /** The team join request this notification is about, when applicable. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "join_request_id")
    private TeamJoinRequest joinRequest;

    @Column(nullable = false)
    private boolean readFlag = false;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() { createdAt = OffsetDateTime.now(); }
}
