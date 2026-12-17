package com.ticketing.event.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TicketZoneRecord(
        Long id,
        Long eventId,
        String zoneName,
        BigDecimal price,
        int capacity,
        int remaining,
        long version,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
