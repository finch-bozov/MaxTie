package com.maxtie.enums;

import lombok.Getter;

/** A rateable player attribute (1..20), grouped by category. */
@Getter
public enum PlayerAttribute {
    // Technical
    CROSSING(Category.TECHNICAL, "Crossing"),
    DRIBBLING(Category.TECHNICAL, "Dribbling"),
    FINISHING(Category.TECHNICAL, "Finishing"),
    FIRST_TOUCH(Category.TECHNICAL, "First Touch"),
    HEADING(Category.TECHNICAL, "Heading"),
    LONG_SHOTS(Category.TECHNICAL, "Long Shots"),
    PASSING(Category.TECHNICAL, "Passing"),
    TACKLING(Category.TECHNICAL, "Tackling"),
    // Mental
    AGGRESSION(Category.MENTAL, "Aggression"),
    ANTICIPATION(Category.MENTAL, "Anticipation"),
    COMPOSURE(Category.MENTAL, "Composure"),
    DECISIONS(Category.MENTAL, "Decisions"),
    FLAIR(Category.MENTAL, "Flair"),
    OFF_THE_BALL(Category.MENTAL, "Off the Ball"),
    TEAMWORK(Category.MENTAL, "Teamwork"),
    VISION(Category.MENTAL, "Vision"),
    WORK_RATE(Category.MENTAL, "Work Rate"),
    // Physical
    PACE(Category.PHYSICAL, "Pace"),
    STAMINA(Category.PHYSICAL, "Stamina"),
    STRENGTH(Category.PHYSICAL, "Strength"),
    // Other
    GOALKEEPING(Category.OTHER, "Goalkeeping"),
    DEFENDING(Category.OTHER, "Defending");

    public static final int MIN = 1;
    public static final int MAX = 20;

    private final Category category;
    private final String label;

    PlayerAttribute(Category category, String label) {
        this.category = category;
        this.label = label;
    }

    @Getter
    public enum Category {
        TECHNICAL("Technical"), MENTAL("Mental"), PHYSICAL("Physical"), OTHER("Other");

        private final String label;
        Category(String label) { this.label = label; }
    }
}
