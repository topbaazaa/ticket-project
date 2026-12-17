package com.ticketing.booking.infrastructure.web.dto;

import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// แยก DTO (Java record) ออกจาก JPA Entity ทั้งขาเข้าและขาออก เพื่อป้องกัน Mass Assignment
public final class BookingDtos {

    private BookingDtos() {
    }

    public record CreateAtomicBookingRequest(
            @Schema(example = "1", description = "Ticket Zone ID (จาก event-service)")
            @NotNull(message = "zoneId is required")
            @Positive(message = "zoneId must be positive")
            Long zoneId,

            @Schema(example = "2", description = "จำนวนตั๋วที่ต้องการจอง (1-20; ทดลองใส่ >= 10 เพื่อจำลอง Payment Failed + คืนสต็อก)")
            @Min(value = 1, message = "qty must be at least 1")
            @Max(value = 20, message = "qty must not exceed 20")
            int qty
    ) {
    }

    public record PessimisticBookingRequest(
            @Schema(description = "รายการโซนที่ต้องการจองพร้อมกัน (ระบบจะเรียงลำดับ zoneId ก่อน SELECT ... FOR UPDATE เพื่อกัน Deadlock)")
            @NotEmpty(message = "items must not be empty")
            List<@Valid ZoneItemRequest> items
    ) {
    }

    public record ZoneItemRequest(
            @Schema(example = "2")
            @NotNull(message = "zoneId is required")
            @Positive(message = "zoneId must be positive")
            Long zoneId,

            @Schema(example = "1")
            @Min(value = 1, message = "qty must be at least 1")
            @Max(value = 20, message = "qty must not exceed 20")
            int qty
    ) {
    }

    public record UpdateBookingStatusRequest(
            @Schema(example = "CANCELLED", description = "สถานะเป้าหมาย (CONFIRMED หรือ CANCELLED)")
            @NotNull(message = "status is required")
            BookingStatus status
    ) {
    }

    public record BookingResponse(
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
        public static BookingResponse fromDomain(Booking b) {
            return new BookingResponse(
                    b.id(),
                    b.userId(),
                    b.zoneId(),
                    b.qty(),
                    b.status(),
                    b.lockingStrategy(),
                    b.version(),
                    b.createdAt(),
                    b.updatedAt()
            );
        }
    }

    public record DevTokenRequest(
            @Schema(example = "user-1")
            @NotBlank(message = "userId must not be blank")
            @Size(max = 100)
            String userId,

            @Schema(example = "USER")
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
