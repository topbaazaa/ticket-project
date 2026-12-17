package com.ticketing.notification.service;

import com.ticketing.notification.config.NotificationMetrics;
import com.ticketing.notification.dto.NotificationDtos.BookingCreatedEvent;
import com.ticketing.notification.dto.NotificationDtos.PaymentResultEvent;
import com.ticketing.notification.entity.NotificationLogEntity;
import com.ticketing.notification.exception.NotificationNotFoundException;
import com.ticketing.notification.exception.UnauthorizedNotificationAccessException;
import com.ticketing.notification.repository.NotificationLogRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationLogRepository repository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        NotificationMetrics metrics = new NotificationMetrics(new SimpleMeterRegistry());
        notificationService = new NotificationService(repository, metrics);
    }

    @Test
    @DisplayName("Happy path: booking.created dispatches booking received notification")
    void handleBookingCreated_happyPath() {
        UUID eventId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, bookingId, 1L, 2, "user-1", Instant.now());

        when(repository.existsByEventId(eventId)).thenReturn(false);
        when(repository.save(any(NotificationLogEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.handleBookingCreated(event);

        ArgumentCaptor<NotificationLogEntity> captor = ArgumentCaptor.forClass(NotificationLogEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("BOOKING_CREATED");
        assertThat(captor.getValue().getUserId()).isEqualTo("user-1");
        assertThat(captor.getValue().getBookingId()).isEqualTo(bookingId);
    }

    @Test
    @DisplayName("Happy path: payment.completed dispatches E-Ticket confirmation notification")
    void handlePaymentResult_completed() {
        UUID eventId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        PaymentResultEvent event = new PaymentResultEvent(
                eventId, bookingId, 1L, 2, "user-1", "COMPLETED", null, Instant.now()
        );

        when(repository.existsByEventId(eventId)).thenReturn(false);
        when(repository.save(any(NotificationLogEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.handlePaymentResult(event);

        ArgumentCaptor<NotificationLogEntity> captor = ArgumentCaptor.forClass(NotificationLogEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("PAYMENT_COMPLETED");
        assertThat(captor.getValue().getSubject()).contains("E-Ticket");
    }

    @Test
    @DisplayName("Idempotency case: duplicate eventId is skipped without saving another notification")
    void handleBookingCreated_duplicateSkipped() {
        UUID eventId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, UUID.randomUUID(), 1L, 2, "user-1", Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(true);

        notificationService.handleBookingCreated(event);

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Unauthorized/IDOR case: user cannot access another user's notification")
    void getByIdForUser_idorBlocked() {
        UUID id = UUID.randomUUID();
        NotificationLogEntity entity = new NotificationLogEntity(
                id, UUID.randomUUID(), UUID.randomUUID(), "user-1", "PAYMENT_COMPLETED", "EMAIL", "Subj", "Summary"
        );
        when(repository.findById(id)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> notificationService.getByIdForUser("user-2", id))
                .isInstanceOf(UnauthorizedNotificationAccessException.class);
    }

    @Test
    @DisplayName("Error case: unknown notification ID throws NotificationNotFoundException")
    void getByIdForUser_notFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.getByIdForUser("user-1", id))
                .isInstanceOf(NotificationNotFoundException.class);
    }
}
