package com.maxtie.entity;

import com.maxtie.enums.MatchVibe;
import com.maxtie.enums.TeamBalance;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "event_feedback")
@Getter @Setter
public class EventFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private Player player;

    @Convert(converter = MatchVibe.JpaConverter.class)
    @Column(name = "match_vibe", nullable = false)
    private MatchVibe matchVibe;

    @Convert(converter = TeamBalance.JpaConverter.class)
    @Column(name = "team_balance", nullable = false)
    private TeamBalance teamBalance;

    @Column(name = "match_rating", nullable = false)
    private Short matchRating;

    @Column(name = "would_play_again", nullable = false)
    private boolean wouldPlayAgain = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mvp_player_id")
    private Player mvp;

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EventFeedbackRating> ratings = new HashSet<>();

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    void prePersist() { createdAt = updatedAt = OffsetDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = OffsetDateTime.now(); }
}
