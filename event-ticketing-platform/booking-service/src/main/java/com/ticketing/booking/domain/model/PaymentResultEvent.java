package com.ticketing.booking.domain.model;

import java.time.Instant;
import java.util.UUID;

public record PaymentResultEvent(
        UUID eventId,
        UUID bookingId,
        Long zoneId,
        int qty,
        String userId,
        String status,
        String reason,
        Instant occurredAt
) {
}
