package com.ticketing.notification.dto;

import com.ticketing.notification.entity.NotificationLogEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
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

    public record SendTestNotificationRequest(
            @Schema(example = "EMAIL")
            @NotBlank(message = "channel must not be blank")
            @Size(max = 30)
            String channel,

            @Schema(example = "Test Ticket Reminder")
            @NotBlank(message = "subject must not be blank")
            @Size(max = 200)
            String subject,

            @Schema(example = "Your concert starts in 2 hours.")
            @NotBlank(message = "message must not be blank")
            @Size(max = 500)
            String message
    ) {
    }

    public record NotificationResponse(
            UUID id,
            UUID eventId,
            UUID bookingId,
            String userId,
            String eventType,
            String channel,
            String subject,
            String messageSummary,
            OffsetDateTime sentAt
    ) {
        public static NotificationResponse fromEntity(NotificationLogEntity entity) {
            return new NotificationResponse(
                    entity.getId(),
                    entity.getEventId(),
                    entity.getBookingId(),
                    entity.getUserId(),
                    entity.getEventType(),
                    entity.getChannel(),
                    entity.getSubject(),
                    entity.getMessageSummary(),
                    entity.getSentAt()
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
