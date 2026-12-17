package com.ticketing.event.dto;

import com.ticketing.event.model.EventStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record EventResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Bangkok Rock Festival 2026") String title,
        @Schema(example = "Annual live rock concert featuring top regional bands.") String description,
        @Schema(example = "Rajamangala National Stadium") String venue,
        @Schema(example = "2026-12-30T19:00:00+07:00") OffsetDateTime eventDate,
        @Schema(example = "PUBLISHED") EventStatus status,
        @Schema(example = "organizer-1") String createdBy,
        OffsetDateTime createdAt
) {
    public record TicketZoneResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "1") Long eventId,
            @Schema(example = "VIP Front Row") String zoneName,
            @Schema(example = "5500.00") BigDecimal price,
            @Schema(example = "100") int capacity,
            @Schema(example = "100") int remaining,
            @Schema(example = "0") long version
    ) {
    }

    public record EventDetailResponse(
            EventResponse event,
            List<TicketZoneResponse> zones
    ) {
    }
}
