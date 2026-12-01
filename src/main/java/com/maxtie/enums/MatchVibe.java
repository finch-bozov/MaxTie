package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum MatchVibe {
    CHILL("Chill"),
    INTENSE("Intense"),
    UNPLAYABLE("Unplayable");

    private final String value;
    MatchVibe(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static MatchVibe fromValue(String value) {
        for (MatchVibe v : values()) {
            if (v.value.equalsIgnoreCase(value) || v.name().equalsIgnoreCase(value)) return v;
        }
        throw new IllegalArgumentException("Unknown MatchVibe: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<MatchVibe, String> {
        public String convertToDatabaseColumn(MatchVibe e) { return e == null ? null : e.value; }
        public MatchVibe convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
