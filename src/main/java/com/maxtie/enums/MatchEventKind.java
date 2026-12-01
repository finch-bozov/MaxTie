package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** The kind of in-match event being logged. */
public enum MatchEventKind {
    GOAL("Goal"),
    SUBSTITUTION("Substitution"),
    YELLOW_CARD("Yellow Card"),
    RED_CARD("Red Card");

    private final String value;
    MatchEventKind(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static MatchEventKind fromValue(String value) {
        for (MatchEventKind k : values()) {
            if (k.value.equalsIgnoreCase(value) || k.name().equalsIgnoreCase(value)) return k;
        }
        throw new IllegalArgumentException("Unknown MatchEventKind: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<MatchEventKind, String> {
        public String convertToDatabaseColumn(MatchEventKind e) { return e == null ? null : e.value; }
        public MatchEventKind convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
