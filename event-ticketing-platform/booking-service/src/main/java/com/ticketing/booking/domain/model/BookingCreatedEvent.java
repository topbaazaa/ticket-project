package com.ticketing.booking.domain.model;

import java.time.Instant;
import java.util.UUID;

public record BookingCreatedEvent(
        UUID eventId,
        UUID bookingId,
        Long zoneId,
        int qty,
        String userId,
        Instant occurredAt
) {
}
