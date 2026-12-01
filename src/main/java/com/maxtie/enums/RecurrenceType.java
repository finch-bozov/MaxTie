package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum RecurrenceType {
    NONE("None"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    BIWEEKLY("BiWeekly"),
    MONTHLY("Monthly");

    private final String value;
    RecurrenceType(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static RecurrenceType fromValue(String value) {
        for (RecurrenceType t : values()) {
            if (t.value.equalsIgnoreCase(value)) return t;
        }
        throw new IllegalArgumentException("Unknown RecurrenceType: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<RecurrenceType, String> {
        public String convertToDatabaseColumn(RecurrenceType e) { return e == null ? null : e.value; }
        public RecurrenceType convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
