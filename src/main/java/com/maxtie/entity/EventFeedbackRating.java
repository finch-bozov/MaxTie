package com.maxtie.entity;

import com.maxtie.enums.PlayerAttribute;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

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

    /** Optional detailed attribute ratings (1..20) for the rated player. */
    @ElementCollection
    @CollectionTable(name = "event_feedback_rating_attributes", joinColumns = @JoinColumn(name = "rating_id"))
    @MapKeyColumn(name = "attribute")
    @MapKeyEnumerated(EnumType.STRING)
    @Column(name = "value", nullable = false)
    private Map<PlayerAttribute, Short> attributes = new HashMap<>();
}
