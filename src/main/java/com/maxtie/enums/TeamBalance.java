package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum TeamBalance {
    UNBALANCED("Unbalanced"),
    SOMEWHAT_BALANCED("Somewhat Balanced"),
    WELL_BALANCED("Well Balanced");

    private final String value;
    TeamBalance(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static TeamBalance fromValue(String value) {
        for (TeamBalance v : values()) {
            if (v.value.equalsIgnoreCase(value) || v.name().equalsIgnoreCase(value)) return v;
        }
        throw new IllegalArgumentException("Unknown TeamBalance: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<TeamBalance, String> {
        public String convertToDatabaseColumn(TeamBalance e) { return e == null ? null : e.value; }
        public TeamBalance convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
