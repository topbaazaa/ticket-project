package com.ticketing.booking.application.service;

import com.ticketing.booking.application.port.in.BookingUseCase;
import com.ticketing.booking.application.port.out.BookingMetricsPort;
import com.ticketing.booking.application.port.out.BookingRepositoryPort;
import com.ticketing.booking.application.port.out.EventPublisherPort;
import com.ticketing.booking.application.port.out.IdempotencyPort;
import com.ticketing.booking.application.port.out.QuotaPort;
import com.ticketing.booking.domain.exception.BookingNotFoundException;
import com.ticketing.booking.domain.exception.IdempotencyConflictException;
import com.ticketing.booking.domain.exception.InsufficientQuotaException;
import com.ticketing.booking.domain.exception.InvalidIdempotencyKeyException;
import com.ticketing.booking.domain.exception.UnauthorizedBookingAccessException;
import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingCreatedEvent;
import com.ticketing.booking.domain.model.BookingStatus;
import com.ticketing.booking.domain.model.PaymentResultEvent;
import com.ticketing.booking.domain.model.ZoneOrderLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Stateless Service: ไม่เก็บ Mutable State ใน Field ของ Singleton Bean เพื่อความปลอดภัยแบบ Thread-Safe
@Service
public class BookingService implements BookingUseCase {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final QuotaPort quotaPort;
    private final BookingRepositoryPort bookingRepositoryPort;
    private final IdempotencyPort idempotencyPort;
    private final EventPublisherPort eventPublisherPort;
    private final BookingOptimisticRetryService optimisticRetryService;
    private final BookingMetricsPort metricsPort;

    public BookingService(QuotaPort quotaPort,
                          BookingRepositoryPort bookingRepositoryPort,
                          IdempotencyPort idempotencyPort,
                          EventPublisherPort eventPublisherPort,
                          BookingOptimisticRetryService optimisticRetryService,
                          BookingMetricsPort metricsPort) {
        this.quotaPort = quotaPort;
        this.bookingRepositoryPort = bookingRepositoryPort;
        this.idempotencyPort = idempotencyPort;
        this.eventPublisherPort = eventPublisherPort;
        this.optimisticRetryService = optimisticRetryService;
        this.metricsPort = metricsPort;
    }

    @Override
    @Transactional
    public Booking createBookingAtomic(String currentUserId, Long zoneId, int qty, String rawIdempotencyKey) {
        return metricsPort.recordBookingCreation("atomic", () -> {
            UUID idempotencyKey = parseIdempotencyKey(rawIdempotencyKey);

            // Idempotency Check: หากเคยส่ง Idempotency-Key นี้มาแล้ว ให้คืนผลลัพธ์เดิมทันทีโดยไม่ตัดโควตาซ้ำ
            Optional<Booking> existingBooking = checkExistingIdempotency(idempotencyKey, currentUserId);
            if (existingBooking.isPresent()) {
                metricsPort.incrementIdempotentHit();
                log.info("Idempotency hit: returning existing bookingId={} strategy=atomic", existingBooking.get().id());
                return existingBooking.get();
            }

            // ตัดโควตาแบบ Atomic SQL ป้องกันการจองเกินสต็อกภายใต้ Concurrency สูง
            boolean deducted = quotaPort.deductAtomic(zoneId, qty);
            if (!deducted) {
                metricsPort.incrementBookingFailed("insufficient_quota");
                throw new InsufficientQuotaException(zoneId, qty);
            }

            UUID bookingId = UUID.randomUUID();
            Booking saved = bookingRepositoryPort.save(new Booking(
                    bookingId,
                    currentUserId,
                    zoneId,
                    qty,
                    BookingStatus.PENDING_PAYMENT,
                    "ATOMIC_SQL",
                    null,
                    OffsetDateTime.now(),
                    OffsetDateTime.now()
            ));

            saveIdempotencyKeyOrThrow(idempotencyKey, currentUserId, saved.id());

            // ส่ง Event เข้า Kafka หลัง Transaction Commit เท่านั้น (AFTER_COMMIT)
            eventPublisherPort.publishBookingCreated(new BookingCreatedEvent(
                    UUID.randomUUID(),
                    saved.id(),
                    saved.zoneId(),
                    saved.qty(),
                    saved.userId(),
                    Instant.now()
            ));

            metricsPort.incrementBookingCreated("atomic");
            log.info("Booking created bookingId={} zoneId={} qty={} strategy=ATOMIC_SQL", saved.id(), zoneId, qty);
            return saved;
        });
    }

    @Override
    @Transactional
    public List<Booking> createBookingPessimistic(String currentUserId,
                                                  List<ZoneOrderLine> orderLines,
                                                  String rawIdempotencyKey) {
        return metricsPort.recordBookingCreation("pessimistic", () -> {
            UUID idempotencyKey = parseIdempotencyKey(rawIdempotencyKey);

            Optional<Booking> existingBooking = checkExistingIdempotency(idempotencyKey, currentUserId);
            if (existingBooking.isPresent()) {
                metricsPort.incrementIdempotentHit();
                log.info("Idempotency hit: returning existing bookingId={} strategy=pessimistic", existingBooking.get().id());
                return List.of(existingBooking.get());
            }

            // ป้องกัน Deadlock: QuotaPort จะเรียงลำดับ zoneId ก่อนรัน SELECT ... FOR UPDATE เสมอ
            quotaPort.deductWithPessimisticLockOrdered(orderLines);

            List<Booking> createdBookings = new ArrayList<>();
            for (ZoneOrderLine line : orderLines) {
                UUID bookingId = UUID.randomUUID();
                Booking saved = bookingRepositoryPort.save(new Booking(
                        bookingId,
                        currentUserId,
                        line.zoneId(),
                        line.qty(),
                        BookingStatus.PENDING_PAYMENT,
                        "PESSIMISTIC_FOR_UPDATE",
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                ));
                createdBookings.add(saved);

                eventPublisherPort.publishBookingCreated(new BookingCreatedEvent(
                        UUID.randomUUID(),
                        saved.id(),
                        saved.zoneId(),
                        saved.qty(),
                        saved.userId(),
                        Instant.now()
                ));
            }

            saveIdempotencyKeyOrThrow(idempotencyKey, currentUserId, createdBookings.get(0).id());
            metricsPort.incrementBookingCreated("pessimistic");
            log.info("Pessimistic booking created count={} primaryBookingId={}",
                    createdBookings.size(), createdBookings.get(0).id());
            return createdBookings;
        });
    }

    @Override
    public Booking updateBookingStatusOptimistic(String currentUserId, UUID bookingId, BookingStatus targetStatus) {
        // เรียกผ่าน OptimisticRetryService ที่วาง @Retryable อยู่นอก @Transactional
        return optimisticRetryService.updateStatusWithRetry(currentUserId, bookingId, targetStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public Booking getBookingForUser(String currentUserId, UUID bookingId) {
        Booking booking = bookingRepositoryPort.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        // ป้องกัน IDOR: อนุญาตให้ดูได้เฉพาะ Booking ของ currentUserId ที่ยืนยันตัวตนจาก JWT เท่านั้น
        if (!booking.userId().equals(currentUserId)) {
            metricsPort.incrementBookingFailed("unauthorized_idor");
            throw new UnauthorizedBookingAccessException(
                    "Access denied: booking id=" + bookingId + " does not belong to current user"
            );
        }
        return booking;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> listBookingsForUser(String currentUserId) {
        return bookingRepositoryPort.findByUserId(currentUserId);
    }

    @Override
    public void handlePaymentResult(PaymentResultEvent paymentResult) {
        BookingStatus targetStatus = "COMPLETED".equalsIgnoreCase(paymentResult.status())
                ? BookingStatus.CONFIRMED
                : BookingStatus.CANCELLED;

        // อัปเดตสถานะการจองจากผล Payment (หาก payment.failed จะคืนสต็อกอัตโนมัติใน BookingTransactionalUpdater)
        optimisticRetryService.updateStatusWithRetry(null, paymentResult.bookingId(), targetStatus);
        log.info("Applied payment result bookingId={} paymentStatus={} bookingStatus={}",
                paymentResult.bookingId(), paymentResult.status(), targetStatus);
    }

    private UUID parseIdempotencyKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            metricsPort.incrementBookingFailed("missing_idempotency_key");
            throw new InvalidIdempotencyKeyException("Header 'Idempotency-Key' (UUID) is required");
        }
        try {
            return UUID.fromString(rawKey.trim());
        } catch (IllegalArgumentException ex) {
            metricsPort.incrementBookingFailed("invalid_idempotency_key");
            throw new InvalidIdempotencyKeyException("Header 'Idempotency-Key' must be a valid UUID");
        }
    }

    private Optional<Booking> checkExistingIdempotency(UUID idempotencyKey, String currentUserId) {
        Optional<IdempotencyPort.IdempotencyRecord> recordOpt = idempotencyPort.findByKey(idempotencyKey);
        if (recordOpt.isEmpty()) {
            return Optional.empty();
        }
        IdempotencyPort.IdempotencyRecord record = recordOpt.get();
        // ป้องกัน IDOR ผ่านการเดา Idempotency-Key ของผู้อื่น
        if (!record.userId().equals(currentUserId)) {
            metricsPort.incrementBookingFailed("idempotency_key_conflict");
            throw new IdempotencyConflictException("Idempotency-Key belongs to another user");
        }
        return bookingRepositoryPort.findById(record.bookingId());
    }

    private void saveIdempotencyKeyOrThrow(UUID idempotencyKey, String currentUserId, UUID bookingId) {
        try {
            idempotencyPort.save(idempotencyKey, currentUserId, bookingId);
        } catch (DataIntegrityViolationException ex) {
            metricsPort.incrementBookingFailed("concurrent_idempotency_conflict");
            throw new IdempotencyConflictException("Duplicate concurrent request detected for Idempotency-Key");
        }
    }
}
