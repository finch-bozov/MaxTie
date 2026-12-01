package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum EventStatus {
    WILL_BE_PLAYED("Will Be Played"),
    CANCELLED("Cancelled"),
    FINISHED("Finished"),
    ONGOING("Ongoing");

    private final String value;
    EventStatus(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static EventStatus fromValue(String value) {
        for (EventStatus s : values()) {
            if (s.value.equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Unknown EventStatus: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<EventStatus, String> {
        public String convertToDatabaseColumn(EventStatus e) { return e == null ? null : e.value; }
        public EventStatus convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
