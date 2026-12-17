package com.ticketing.booking.infrastructure.web;

import com.ticketing.booking.application.port.in.BookingUseCase;
import com.ticketing.booking.domain.model.ZoneOrderLine;
import com.ticketing.booking.infrastructure.web.config.OpenApiConfig;
import com.ticketing.booking.infrastructure.web.dto.BookingDtos.BookingResponse;
import com.ticketing.booking.infrastructure.web.dto.BookingDtos.CreateAtomicBookingRequest;
import com.ticketing.booking.infrastructure.web.dto.BookingDtos.PessimisticBookingRequest;
import com.ticketing.booking.infrastructure.web.dto.BookingDtos.UpdateBookingStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
@Tag(name = "Bookings", description = "ระบบจองตั๋ว (Hexagonal Architecture + Atomic / Pessimistic / Optimistic Locking + Idempotency-Key)")
public class BookingController {

    private final BookingUseCase bookingUseCase;

    public BookingController(BookingUseCase bookingUseCase) {
        this.bookingUseCase = bookingUseCase;
    }

    @PostMapping("/atomic")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "จองตั๋วด้วย Atomic SQL + Idempotency-Key",
            description = "ตัดโควตาด้วย UPDATE ticket_zones SET remaining = remaining - :qty WHERE id = :zoneId AND remaining >= :qty และส่ง booking.created เข้า Kafka หลัง Commit"
    )
    public BookingResponse createBookingAtomic(
            @Parameter(description = "UUID สำหรับป้องกันการยิงจองซ้ำ", example = "11111111-1111-1111-1111-111111111111", required = true)
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateAtomicBookingRequest request,
            Authentication authentication) {
        // ป้องกัน IDOR: ดึง currentUserId จาก SecurityContext (JWT) เสมอ ไม่รับ userId จาก Request Body
        String currentUserId = authentication.getName();
        return BookingResponse.fromDomain(
                bookingUseCase.createBookingAtomic(currentUserId, request.zoneId(), request.qty(), idempotencyKey)
        );
    }

    @PostMapping("/pessimistic")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "จองตั๋วหลายโซนด้วย Pessimistic Locking (SELECT ... FOR UPDATE)",
            description = "เรียงลำดับ zoneId จากน้อยไปมากก่อนล็อกแถวเพื่อป้องกัน Deadlock พร้อมรองรับ Idempotency-Key"
    )
    public List<BookingResponse> createBookingPessimistic(
            @Parameter(description = "UUID สำหรับป้องกันการยิงจองซ้ำ", example = "22222222-2222-2222-2222-222222222222", required = true)
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PessimisticBookingRequest request,
            Authentication authentication) {
        String currentUserId = authentication.getName();
        List<ZoneOrderLine> orderLines = request.items().stream()
                .map(i -> new ZoneOrderLine(i.zoneId(), i.qty()))
                .toList();
        return bookingUseCase.createBookingPessimistic(currentUserId, orderLines, idempotencyKey)
                .stream()
                .map(BookingResponse::fromDomain)
                .toList();
    }

    @PatchMapping("/{bookingId}/status")
    @Operation(
            summary = "อัปเดตสถานะการจองด้วย Optimistic Locking (@Version + @Retryable นอก @Transactional)",
            description = "อนุญาตเฉพาะเจ้าของ Booking และหากเปลี่ยนเป็น CANCELLED จะคืนโควตาที่นั่งให้อัตโนมัติ"
    )
    public BookingResponse updateBookingStatusOptimistic(
            @PathVariable UUID bookingId,
            @Valid @RequestBody UpdateBookingStatusRequest request,
            Authentication authentication) {
        String currentUserId = authentication.getName();
        return BookingResponse.fromDomain(
                bookingUseCase.updateBookingStatusOptimistic(currentUserId, bookingId, request.status())
        );
    }

    @GetMapping("/{bookingId}")
    @Operation(
            summary = "ดูรายละเอียดการจองตาม ID (ป้องกัน IDOR)",
            description = "หากใช้ Token ของ User อื่นมายิงดู Booking นี้จะได้รับ 403 Forbidden"
    )
    public BookingResponse getBookingById(@PathVariable UUID bookingId, Authentication authentication) {
        String currentUserId = authentication.getName();
        return BookingResponse.fromDomain(bookingUseCase.getBookingForUser(currentUserId, bookingId));
    }

    @GetMapping("/me")
    @Operation(summary = "ดูประวัติการจองทั้งหมดของตนเอง (ดึง userId จาก JWT)")
    public List<BookingResponse> listMyBookings(Authentication authentication) {
        String currentUserId = authentication.getName();
        return bookingUseCase.listBookingsForUser(currentUserId)
                .stream()
                .map(BookingResponse::fromDomain)
                .toList();
    }
}
