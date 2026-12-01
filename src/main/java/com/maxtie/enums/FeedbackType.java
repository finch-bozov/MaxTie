package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum FeedbackType {
    POSITIVE("Positive"),
    NEGATIVE("Negative");

    private final String value;
    FeedbackType(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static FeedbackType fromValue(String value) {
        for (FeedbackType t : values()) {
            if (t.value.equalsIgnoreCase(value)) return t;
        }
        throw new IllegalArgumentException("Unknown FeedbackType: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<FeedbackType, String> {
        public String convertToDatabaseColumn(FeedbackType e) { return e == null ? null : e.value; }
        public FeedbackType convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
