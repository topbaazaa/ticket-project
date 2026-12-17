package com.ticketing.booking.application.service;

import com.ticketing.booking.application.port.out.BookingRepositoryPort;
import com.ticketing.booking.application.port.out.QuotaPort;
import com.ticketing.booking.domain.exception.UnauthorizedBookingAccessException;
import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingTransactionalUpdaterTest {

    @Mock
    private BookingRepositoryPort bookingRepositoryPort;
    @Mock
    private QuotaPort quotaPort;

    private BookingTransactionalUpdater updater;

    @BeforeEach
    void setUp() {
        updater = new BookingTransactionalUpdater(bookingRepositoryPort, quotaPort);
    }

    @Test
    @DisplayName("Cancelling a pending booking updates status via optimistic lock and restores quota")
    void updateStatus_cancelRestoresQuota() {
        UUID bookingId = UUID.randomUUID();
        Booking existing = new Booking(
                bookingId, "user-1", 1L, 3, BookingStatus.PENDING_PAYMENT,
                "ATOMIC_SQL", 0L, OffsetDateTime.now(), OffsetDateTime.now()
        );
        Booking cancelled = new Booking(
                bookingId, "user-1", 1L, 3, BookingStatus.CANCELLED,
                "ATOMIC_SQL", 1L, existing.createdAt(), OffsetDateTime.now()
        );

        when(bookingRepositoryPort.findById(bookingId)).thenReturn(Optional.of(existing));
        when(bookingRepositoryPort.updateStatusWithOptimisticLock(bookingId, BookingStatus.CANCELLED))
                .thenReturn(cancelled);

        Booking result = updater.updateStatusInNewTransaction("user-1", bookingId, BookingStatus.CANCELLED);

        assertThat(result.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(result.version()).isEqualTo(1L);
        verify(quotaPort).restoreQuota(1L, 3);
    }

    @Test
    @DisplayName("Unauthorized user cannot cancel another user's booking (anti-IDOR)")
    void updateStatus_idorBlocked() {
        UUID bookingId = UUID.randomUUID();
        Booking existing = new Booking(
                bookingId, "user-1", 1L, 2, BookingStatus.PENDING_PAYMENT,
                "ATOMIC_SQL", 0L, OffsetDateTime.now(), OffsetDateTime.now()
        );
        when(bookingRepositoryPort.findById(bookingId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> updater.updateStatusInNewTransaction("attacker", bookingId, BookingStatus.CANCELLED))
                .isInstanceOf(UnauthorizedBookingAccessException.class);

        verify(quotaPort, never()).restoreQuota(1L, 2);
    }
}
