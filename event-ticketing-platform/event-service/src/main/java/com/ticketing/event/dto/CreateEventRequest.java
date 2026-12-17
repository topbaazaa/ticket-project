package com.ticketing.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

// แยก Request DTO เป็น Java record เพื่อป้องกัน Mass Assignment (ไม่รับ Entity หรือฟิลด์ต้องห้ามอย่าง createdBy/id)
public record CreateEventRequest(
        @Schema(example = "Chiang Mai Indie Night 2027")
        @NotBlank(message = "title must not be blank")
        @Size(max = 200, message = "title must not exceed 200 characters")
        String title,

        @Schema(example = "Live acoustic and indie music festival under the stars.")
        @Size(max = 2000, message = "description must not exceed 2000 characters")
        String description,

        @Schema(example = "Nimman Convention Hall")
        @NotBlank(message = "venue must not be blank")
        @Size(max = 200, message = "venue must not exceed 200 characters")
        String venue,

        @Schema(example = "2027-02-14T18:30:00+07:00")
        @NotNull(message = "eventDate is required")
        @FutureOrPresent(message = "eventDate must be in the present or future")
        OffsetDateTime eventDate,

        @Schema(description = "Optional initial ticket zones for the event")
        List<@jakarta.validation.Valid CreateTicketZoneRequest> zones
) {
    public record CreateTicketZoneRequest(
            @Schema(example = "VIP Standing")
            @NotBlank(message = "zoneName must not be blank")
            @Size(max = 100, message = "zoneName must not exceed 100 characters")
            String zoneName,

            @Schema(example = "3500.00")
            @NotNull(message = "price is required")
            @DecimalMin(value = "0.0", inclusive = true, message = "price must be >= 0")
            BigDecimal price,

            @Schema(example = "150")
            @Positive(message = "capacity must be greater than 0")
            int capacity
    ) {
    }
}
