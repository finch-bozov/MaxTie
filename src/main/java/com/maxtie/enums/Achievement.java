package com.maxtie.enums;

import lombok.Getter;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;

import static com.maxtie.enums.PlayerAttribute.*;

/**
 * Player achievements. Two kinds:
 * <ul>
 *   <li><b>Attribute</b> — derived from detailed attribute averages (each 1..20),
 *       scaled so a stat at max (20) maps to 100 via {@code *5}. Unrated stats = 0.
 *       {@code Shooting} is the average of Finishing and Long Shots.</li>
 *   <li><b>Count</b> — career totals (goals, assists, goals+assists, clean sheets),
 *       with Bronze/Silver/Gold/Platinum tiers.</li>
 * </ul>
 * Goalkeeping achievements ({@link #goalkeeping}) are only shown to players with GK
 * as a preferred position; the service filters them.
 */
@Getter
public enum Achievement {
    // --- Attribute achievements (outfield, visible to everyone) ---
    ANCHOR("Anchor", "Pace, Stamina, Strength & Defending averaging 90+", false,
        v -> avg(v, PACE, STAMINA, STRENGTH, DEFENDING) * 5 >= 90),
    ARCHITECT("Architect", "Stamina, Strength & Passing averaging 80+", false,
        v -> avg(v, STAMINA, STRENGTH, PASSING) * 5 >= 80),
    ARTIST("Artist", "Pace, Stamina, Strength & Defending averaging 80+", false,
        v -> avg(v, PACE, STAMINA, STRENGTH, DEFENDING) * 5 >= 80),
    BACKBONE("Backbone", "Passing & Dribbling averaging 80+", false,
        v -> avg(v, PASSING, DRIBBLING) * 5 >= 80),
    CATALYST("Catalyst", "Pace & Passing averaging 80+", false,
        v -> avg(v, PACE, PASSING) * 5 >= 80),
    DEADEYE("Deadeye", "Shooting & Passing averaging 80+", false,
        v -> ((shooting(v) + val(v, PASSING)) / 2) * 5 >= 80),
    ENGINE("Engine", "Pace, Passing & Dribbling averaging 90+", false,
        v -> avg(v, PACE, PASSING, DRIBBLING) * 5 >= 90),
    FINISHER("Finisher", "Shooting & Dribbling averaging 85+", false,
        v -> ((shooting(v) + val(v, DRIBBLING)) / 2) * 5 >= 85),
    GLADIATOR("Gladiator", "Shooting, Dribbling & Defending averaging 80+", false,
        v -> ((shooting(v) + val(v, DRIBBLING) + val(v, DEFENDING)) / 3) * 5 >= 80),
    GUARDIAN("Guardian", "Dribbling & Defending averaging 80+", false,
        v -> avg(v, DRIBBLING, DEFENDING) * 5 >= 80),
    HAWK("Hawk", "Pace, Shooting, Stamina & Strength averaging 80+", false,
        v -> ((val(v, PACE) + shooting(v) + val(v, STAMINA) + val(v, STRENGTH)) / 4) * 5 >= 80),
    HUNTER("Hunter", "Pace & Shooting averaging 90+", false,
        v -> ((val(v, PACE) + shooting(v)) / 2) * 5 >= 90),
    MAESTRO("Maestro", "Shooting, Passing & Dribbling averaging 80+", false,
        v -> ((shooting(v) + val(v, PASSING) + val(v, DRIBBLING)) / 3) * 5 >= 80),
    MARKSMAN("Marksman", "Shooting, Dribbling, Stamina & Strength averaging 80+", false,
        v -> ((shooting(v) + val(v, DRIBBLING) + val(v, STAMINA) + val(v, STRENGTH)) / 4) * 5 >= 80),
    POWERHOUSE("Powerhouse", "Passing & Defending averaging 80+", false,
        v -> avg(v, PASSING, DEFENDING) * 5 >= 80),
    SENTINEL("Sentinel", "Defending, Stamina & Strength averaging 80+", false,
        v -> avg(v, DEFENDING, STAMINA, STRENGTH) * 5 >= 80),
    SHADOW("Shadow", "Pace & Defending averaging 90+", false,
        v -> avg(v, PACE, DEFENDING) * 5 >= 90),
    SNIPER("Sniper", "Shooting, Stamina & Strength averaging 80+", false,
        v -> ((shooting(v) + val(v, STAMINA) + val(v, STRENGTH)) / 3) * 5 >= 80),

    // --- Goalkeeping attribute achievements (GK only). Tiers use strict ">". ---
    GLOVE("Glove", "Goalkeeping above 60 (Basic)", true, v -> val(v, GOALKEEPING) * 5 > 60),
    CAT("Cat", "Goalkeeping above 70 (Bronze)", true, v -> val(v, GOALKEEPING) * 5 > 70),
    SHIELD("Shield", "Goalkeeping above 80 (Silver)", true, v -> val(v, GOALKEEPING) * 5 > 80),
    WALL("Wall", "Goalkeeping above 90 (Gold)", true, v -> val(v, GOALKEEPING) * 5 > 90),

    // --- Count achievements (career totals), tiered ---
    GOAL_MACHINE_BRONZE("Goal Machine (Bronze)", "Score 100 career goals", Metric.GOALS, 100),
    GOAL_MACHINE_SILVER("Goal Machine (Silver)", "Score 250 career goals", Metric.GOALS, 250),
    GOAL_MACHINE_GOLD("Goal Machine (Gold)", "Score 500 career goals", Metric.GOALS, 500),
    GOAL_MACHINE_PLATINUM("Goal Machine (Platinum)", "Score 1000 career goals", Metric.GOALS, 1000),

    TEAM_PLAYER_BRONZE("Team Player (Bronze)", "Record 100 career assists", Metric.ASSISTS, 100),
    TEAM_PLAYER_SILVER("Team Player (Silver)", "Record 250 career assists", Metric.ASSISTS, 250),
    TEAM_PLAYER_GOLD("Team Player (Gold)", "Record 500 career assists", Metric.ASSISTS, 500),
    TEAM_PLAYER_PLATINUM("Team Player (Platinum)", "Record 1000 career assists", Metric.ASSISTS, 1000),

    KING_BRONZE("King (Bronze)", "1000 career goals + assists", Metric.GOALS_PLUS_ASSISTS, 1000),
    KING_SILVER("King (Silver)", "2500 career goals + assists", Metric.GOALS_PLUS_ASSISTS, 2500),
    KING_GOLD("King (Gold)", "5000 career goals + assists", Metric.GOALS_PLUS_ASSISTS, 5000),
    KING_PLATINUM("King (Platinum)", "10000 career goals + assists", Metric.GOALS_PLUS_ASSISTS, 10000),

    DEFENSIVE_WALL_BRONZE("Defensive Wall (Bronze)", "Keep 100 career clean sheets", Metric.CLEAN_SHEETS, 100),
    DEFENSIVE_WALL_SILVER("Defensive Wall (Silver)", "Keep 250 career clean sheets", Metric.CLEAN_SHEETS, 250),
    DEFENSIVE_WALL_GOLD("Defensive Wall (Gold)", "Keep 500 career clean sheets", Metric.CLEAN_SHEETS, 500),
    DEFENSIVE_WALL_PLATINUM("Defensive Wall (Platinum)", "Keep 1000 career clean sheets", Metric.CLEAN_SHEETS, 1000);

    /** Career metric a count achievement is measured against. */
    public enum Metric { GOALS, ASSISTS, GOALS_PLUS_ASSISTS, CLEAN_SHEETS }

    private final String label;
    private final String description;
    private final boolean goalkeeping;

    // Exactly one of these is set depending on the kind.
    private final Predicate<Map<PlayerAttribute, Double>> attributePredicate;
    private final Metric metric;
    private final long threshold;

    // Attribute achievement
    Achievement(String label, String description, boolean goalkeeping,
                Predicate<Map<PlayerAttribute, Double>> attributePredicate) {
        this.label = label;
        this.description = description;
        this.goalkeeping = goalkeeping;
        this.attributePredicate = attributePredicate;
        this.metric = null;
        this.threshold = 0;
    }

    // Count achievement
    Achievement(String label, String description, Metric metric, long threshold) {
        this.label = label;
        this.description = description;
        this.goalkeeping = false;
        this.attributePredicate = null;
        this.metric = metric;
        this.threshold = threshold;
    }

    public boolean isCount() { return metric != null; }

    /** Earned test for attribute achievements. */
    public boolean earned(Map<PlayerAttribute, Double> values) {
        return attributePredicate != null && attributePredicate.test(values);
    }

    /** Earned test for count achievements, given the player's career totals. */
    public boolean earned(long goals, long assists, long cleanSheets) {
        if (metric == null) return false;
        long actual = switch (metric) {
            case GOALS -> goals;
            case ASSISTS -> assists;
            case GOALS_PLUS_ASSISTS -> goals + assists;
            case CLEAN_SHEETS -> cleanSheets;
        };
        return actual >= threshold;
    }

    private static double val(Map<PlayerAttribute, Double> v, PlayerAttribute a) {
        Double d = v.get(a);
        return d != null ? d : 0.0;
    }

    private static double avg(Map<PlayerAttribute, Double> v, PlayerAttribute... attrs) {
        double sum = 0;
        for (PlayerAttribute a : attrs) sum += val(v, a);
        return sum / attrs.length;
    }

    /** Shooting = average of Finishing and Long Shots (0..20). */
    private static double shooting(Map<PlayerAttribute, Double> v) {
        return (val(v, FINISHING) + val(v, LONG_SHOTS)) / 2;
    }

    public static Map<PlayerAttribute, Double> emptyValues() {
        return new EnumMap<>(PlayerAttribute.class);
    }
}
