package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum MatchType {
    SIX_V_SIX("6v6"),
    NINE_V_NINE("9v9"),
    TEN_V_TEN("10v10"),
    ELEVEN_V_ELEVEN("11v11");

    private final String value;
    MatchType(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static MatchType fromValue(String value) {
        for (MatchType t : values()) {
            if (t.value.equalsIgnoreCase(value)) return t;
        }
        throw new IllegalArgumentException("Unknown MatchType: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<MatchType, String> {
        public String convertToDatabaseColumn(MatchType e) { return e == null ? null : e.value; }
        public MatchType convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
