package com.ticketing.booking.domain.exception;

public class ZoneNotFoundException extends RuntimeException {
    public ZoneNotFoundException(Long zoneId) {
        super("Ticket zone not found: zoneId=" + zoneId);
    }
}
