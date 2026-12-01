package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Category of a user notification. Kept generic so the feed can grow beyond
 * invitations later (e.g. waitlist promotions, cancellations).
 */
public enum NotificationType {
    EVENT_INVITATION("Event Invitation");

    private final String value;
    NotificationType(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static NotificationType fromValue(String value) {
        for (NotificationType t : values()) {
            if (t.value.equalsIgnoreCase(value)) return t;
        }
        throw new IllegalArgumentException("Unknown NotificationType: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<NotificationType, String> {
        public String convertToDatabaseColumn(NotificationType e) { return e == null ? null : e.value; }
        public NotificationType convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
