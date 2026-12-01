package com.maxtie.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "event_teams")
@Getter @Setter
public class EventTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String side;

    @ManyToMany
    @JoinTable(
        name = "event_team_players",
        joinColumns = @JoinColumn(name = "event_team_id"),
        inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private Set<Player> players = new HashSet<>();

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "guest_players", columnDefinition = "text[]")
    private String[] guestPlayers = new String[0];

    @PrePersist
    void validate() {
        if (team == null && (name == null || name.isBlank())) {
            throw new IllegalStateException("EventTeam must have either a team or a name");
        }
    }
}
