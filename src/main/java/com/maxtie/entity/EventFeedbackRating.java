package com.maxtie.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "event_feedback_ratings")
@Getter @Setter
public class EventFeedbackRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feedback_id")
    private EventFeedback feedback;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rated_player_id")
    private Player ratedPlayer;

    /** 1..10; may be null when the player was a no-show. */
    @Column
    private Short rating;

    @Column(name = "no_show", nullable = false)
    private boolean noShow = false;
}
