package com.maxtie.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Lifecycle of an event invitation sent to a player. */
public enum InvitationStatus {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined");

    private final String value;
    InvitationStatus(String value) { this.value = value; }

    @JsonValue
    public String getValue() { return value; }

    @JsonCreator
    public static InvitationStatus fromValue(String value) {
        for (InvitationStatus s : values()) {
            if (s.value.equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Unknown InvitationStatus: " + value);
    }

    @Converter(autoApply = true)
    public static class JpaConverter implements AttributeConverter<InvitationStatus, String> {
        public String convertToDatabaseColumn(InvitationStatus e) { return e == null ? null : e.value; }
        public InvitationStatus convertToEntityAttribute(String s) { return s == null ? null : fromValue(s); }
    }
}
