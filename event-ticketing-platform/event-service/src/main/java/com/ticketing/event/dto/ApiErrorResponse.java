package com.ticketing.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        @Schema(example = "2026-12-17T06:00:00Z") Instant timestamp,
        @Schema(example = "404") int status,
        @Schema(example = "NOT_FOUND") String error,
        @Schema(example = "Event not found: id=999") String message,
        @Schema(example = "/api/v1/events/999") String path,
        @Schema(example = "a3f91b4c-8d2e-4f1a-9a0b-1234567890ab") String requestId,
        Map<String, String> fieldErrors
) {
    public record DevTokenRequest(
            @Schema(example = "organizer-1")
            @NotBlank(message = "userId must not be blank")
            @Size(max = 100)
            String userId,

            @Schema(example = "ORGANIZER")
            @NotBlank(message = "role must not be blank")
            String role
    ) {
    }

    public record DevTokenResponse(
            String tokenType,
            String accessToken,
            String userId,
            String role,
            long expiresInSeconds
    ) {
    }
}
