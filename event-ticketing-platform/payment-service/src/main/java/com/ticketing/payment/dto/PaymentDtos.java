package com.ticketing.payment.dto;

import com.ticketing.payment.entity.PaymentEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record BookingCreatedEvent(
            UUID eventId,
            UUID bookingId,
            Long zoneId,
            int qty,
            String userId,
            Instant occurredAt
    ) {
    }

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

    public record PaymentResponse(
            UUID id,
            UUID eventId,
            UUID bookingId,
            String userId,
            Long zoneId,
            int qty,
            String status,
            String gatewayReference,
            String failureReason,
            OffsetDateTime createdAt
    ) {
        public static PaymentResponse fromEntity(PaymentEntity e) {
            return new PaymentResponse(
                    e.getId(),
                    e.getEventId(),
                    e.getBookingId(),
                    e.getUserId(),
                    e.getZoneId(),
                    e.getQty(),
                    e.getStatus(),
                    e.getGatewayReference(),
                    e.getFailureReason(),
                    e.getCreatedAt()
            );
        }
    }

    public record DevTokenRequest(
            @Schema(example = "user-1")
            @NotBlank @Size(max = 100) String userId,
            @Schema(example = "USER")
            @NotBlank String role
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

    public record ApiErrorResponse(
            Instant timestamp,
            int status,
            String error,
            String message,
            String path,
            String requestId,
            Map<String, String> fieldErrors
    ) {
    }
}
