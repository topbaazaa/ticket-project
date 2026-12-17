package com.ticketing.booking.domain.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Booking(
        UUID id,
        String userId,
        Long zoneId,
        int qty,
        BookingStatus status,
        String lockingStrategy,
        Long version,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
