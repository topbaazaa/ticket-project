package com.ticketing.booking.application.service;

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
import com.ticketing.booking.infrastructure.web.config.BookingMetricsAdapter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private QuotaPort quotaPort;
    @Mock
    private BookingRepositoryPort bookingRepositoryPort;
    @Mock
    private IdempotencyPort idempotencyPort;
    @Mock
    private EventPublisherPort eventPublisherPort;
    @Mock
    private BookingOptimisticRetryService optimisticRetryService;

    private BookingMetricsPort metricsPort;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        metricsPort = new BookingMetricsAdapter(new SimpleMeterRegistry());
        bookingService = new BookingService(
                quotaPort,
                bookingRepositoryPort,
                idempotencyPort,
                eventPublisherPort,
                optimisticRetryService,
                metricsPort
        );
    }

    @Test
    @DisplayName("Happy path: atomic booking deducts quota, saves idempotency key, and publishes event")
    void createBookingAtomic_happyPath() {
        UUID key = UUID.randomUUID();
        when(idempotencyPort.findByKey(key)).thenReturn(Optional.empty());
        when(quotaPort.deductAtomic(1L, 2)).thenReturn(true);
        when(bookingRepositoryPort.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Booking created = bookingService.createBookingAtomic("user-1", 1L, 2, key.toString());

        assertThat(created.userId()).isEqualTo("user-1");
        assertThat(created.zoneId()).isEqualTo(1L);
        assertThat(created.qty()).isEqualTo(2);
        assertThat(created.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(created.lockingStrategy()).isEqualTo("ATOMIC_SQL");

        verify(idempotencyPort).save(key, "user-1", created.id());
        ArgumentCaptor<BookingCreatedEvent> eventCaptor = ArgumentCaptor.forClass(BookingCreatedEvent.class);
        verify(eventPublisherPort).publishBookingCreated(eventCaptor.capture());
        assertThat(eventCaptor.getValue().bookingId()).isEqualTo(created.id());
        assertThat(eventCaptor.getValue().userId()).isEqualTo("user-1");
    }

    @Test
    @DisplayName("Idempotency case: duplicate Idempotency-Key returns existing booking without deducting quota again")
    void createBookingAtomic_duplicateIdempotencyKeyReturnsExisting() {
        UUID key = UUID.randomUUID();
        UUID existingId = UUID.randomUUID();
        Booking existing = new Booking(
                existingId, "user-1", 1L, 2, BookingStatus.PENDING_PAYMENT,
                "ATOMIC_SQL", 0L, OffsetDateTime.now(), OffsetDateTime.now()
        );

        when(idempotencyPort.findByKey(key))
                .thenReturn(Optional.of(new IdempotencyPort.IdempotencyRecord(key, "user-1", existingId)));
        when(bookingRepositoryPort.findById(existingId)).thenReturn(Optional.of(existing));

        Booking result = bookingService.createBookingAtomic("user-1", 1L, 2, key.toString());

        assertThat(result.id()).isEqualTo(existingId);
        verify(quotaPort, never()).deductAtomic(any(), eq(2));
        verify(bookingRepositoryPort, never()).save(any());
        verify(eventPublisherPort, never()).publishBookingCreated(any());
    }

    @Test
    @DisplayName("Security case: reusing another user's Idempotency-Key throws IdempotencyConflictException")
    void createBookingAtomic_otherUsersIdempotencyKeyRejected() {
        UUID key = UUID.randomUUID();
        UUID existingId = UUID.randomUUID();
        when(idempotencyPort.findByKey(key))
                .thenReturn(Optional.of(new IdempotencyPort.IdempotencyRecord(key, "user-1", existingId)));

        assertThatThrownBy(() -> bookingService.createBookingAtomic("user-2", 1L, 2, key.toString()))
                .isInstanceOf(IdempotencyConflictException.class);

        verify(quotaPort, never()).deductAtomic(any(), eq(2));
    }

    @Test
    @DisplayName("Edge case: insufficient quota throws InsufficientQuotaException and does not save booking")
    void createBookingAtomic_insufficientQuota() {
        UUID key = UUID.randomUUID();
        when(idempotencyPort.findByKey(key)).thenReturn(Optional.empty());
        when(quotaPort.deductAtomic(1L, 5)).thenReturn(false);

        assertThatThrownBy(() -> bookingService.createBookingAtomic("user-1", 1L, 5, key.toString()))
                .isInstanceOf(InsufficientQuotaException.class);

        verify(bookingRepositoryPort, never()).save(any());
        verify(eventPublisherPort, never()).publishBookingCreated(any());
    }

    @Test
    @DisplayName("Error case: invalid UUID in Idempotency-Key throws InvalidIdempotencyKeyException")
    void createBookingAtomic_invalidUuidKey() {
        assertThatThrownBy(() -> bookingService.createBookingAtomic("user-1", 1L, 1, "not-a-uuid"))
                .isInstanceOf(InvalidIdempotencyKeyException.class);
    }

    @Test
    @DisplayName("Happy path: pessimistic booking delegates to ordered SELECT FOR UPDATE lock and publishes events")
    void createBookingPessimistic_happyPath() {
        UUID key = UUID.randomUUID();
        List<ZoneOrderLine> lines = List.of(new ZoneOrderLine(3L, 1), new ZoneOrderLine(1L, 2));

        when(idempotencyPort.findByKey(key)).thenReturn(Optional.empty());
        when(bookingRepositoryPort.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Booking> created = bookingService.createBookingPessimistic("user-1", lines, key.toString());

        assertThat(created).hasSize(2);
        verify(quotaPort).deductWithPessimisticLockOrdered(lines);
        verify(idempotencyPort).save(key, "user-1", created.get(0).id());
    }

    @Test
    @DisplayName("Unauthorized/IDOR case: user cannot view another user's booking")
    void getBookingForUser_idorRejected() {
        UUID bookingId = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId, "user-1", 1L, 2, BookingStatus.CONFIRMED,
                "ATOMIC_SQL", 1L, OffsetDateTime.now(), OffsetDateTime.now()
        );
        when(bookingRepositoryPort.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.getBookingForUser("user-2", bookingId))
                .isInstanceOf(UnauthorizedBookingAccessException.class);
    }

    @Test
    @DisplayName("Error case: missing booking throws BookingNotFoundException")
    void getBookingForUser_notFound() {
        UUID bookingId = UUID.randomUUID();
        when(bookingRepositoryPort.findById(bookingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.getBookingForUser("user-1", bookingId))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    @DisplayName("Event handling: payment.failed transitions booking to CANCELLED via optimistic retry service")
    void handlePaymentResult_failedCancelsBooking() {
        UUID bookingId = UUID.randomUUID();
        PaymentResultEvent failedEvent = new PaymentResultEvent(
                UUID.randomUUID(), bookingId, 1L, 2, "user-1", "FAILED", "Insufficient funds", Instant.now()
        );

        bookingService.handlePaymentResult(failedEvent);

        verify(optimisticRetryService).updateStatusWithRetry(null, bookingId, BookingStatus.CANCELLED);
    }
}
