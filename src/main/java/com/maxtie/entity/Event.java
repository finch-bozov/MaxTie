package com.maxtie.entity;

import com.maxtie.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "events")
@Getter @Setter
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_player_id")
    private Player createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_event_id")
    private Event parentEvent;

    private String region;

    @Column(nullable = false)
    private String location;

    /** Optional external map link (e.g. Google Maps URL) to the pitch location. */
    @Column(name = "maps_link", length = 1000)
    private String mapsLink;

    @Column(nullable = false)
    private OffsetDateTime datetime;

    @Column(nullable = false, columnDefinition = "event_status")
    @Convert(converter = EventStatus.JpaConverter.class)
    private EventStatus status = EventStatus.WILL_BE_PLAYED;

    @Column(precision = 5, scale = 2)
    private BigDecimal pitchPrice;

    private String language;

    @Column(nullable = false, columnDefinition = "recurrence_type")
    @Convert(converter = RecurrenceType.JpaConverter.class)
    private RecurrenceType recurrenceType = RecurrenceType.NONE;

    private OffsetDateTime recurrenceUntil;

    @Column(nullable = false, columnDefinition = "match_type")
    @Convert(converter = MatchType.JpaConverter.class)
    private MatchType matchType;

    @Column(nullable = false)
    private Short maxPlayers;

    private String result;

    @Column(columnDefinition = "feedback_type")
    @Convert(converter = FeedbackType.JpaConverter.class)
    private FeedbackType feedback;

    @Column(nullable = false)
    private boolean isOpen = false;

    @Column(nullable = false)
    private boolean waitlistEnabled = false;

    private OffsetDateTime archivedAt;

    @Column(updatable = false)
    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    @ManyToMany
    @JoinTable(
        name = "event_players",
        joinColumns = @JoinColumn(name = "event_id"),
        inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private Set<Player> players = new HashSet<>();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EventTeam> teams = new HashSet<>();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EventWaitlist> waitlist = new HashSet<>();

    @PrePersist
    void prePersist() { createdAt = updatedAt = OffsetDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = OffsetDateTime.now(); }
}
