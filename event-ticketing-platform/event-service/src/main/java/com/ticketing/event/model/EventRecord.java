package com.ticketing.event.model;

import java.time.OffsetDateTime;

public record EventRecord(
        Long id,
        String title,
        String description,
        String venue,
        OffsetDateTime eventDate,
        EventStatus status,
        String createdBy,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
