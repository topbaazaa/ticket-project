package com.ticketing.event.exception;

public class DuplicateZoneNameException extends RuntimeException {
    public DuplicateZoneNameException(Long eventId, String zoneName) {
        super("Zone name '" + zoneName + "' already exists for event id=" + eventId);
    }
}
