package com.ticketing.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ticketing.payment.config.PaymentMetrics;
import com.ticketing.payment.dto.PaymentDtos.BookingCreatedEvent;
import com.ticketing.payment.entity.PaymentEntity;
import com.ticketing.payment.exception.PaymentGatewayUnavailableException;
import com.ticketing.payment.exception.PaymentNotFoundException;
import com.ticketing.payment.exception.UnauthorizedPaymentAccessException;
import com.ticketing.payment.repository.PaymentRepository;
import com.ticketing.payment.service.SimulatedPaymentGatewayClient.GatewayChargeResult;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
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
class PaymentProcessorServiceTest {

    @Mock
    private PaymentPersistenceService persistenceService;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private SimulatedPaymentGatewayClient gatewayClient;
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private PaymentProcessorService processorService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        PaymentMetrics metrics = new PaymentMetrics(new SimpleMeterRegistry());
        processorService = new PaymentProcessorService(
                persistenceService,
                paymentRepository,
                gatewayClient,
                kafkaTemplate,
                objectMapper,
                metrics,
                "payment.completed",
                "payment.failed"
        );
    }

    @Test
    @DisplayName("Happy path: processes payment outside transaction and publishes payment.completed")
    @SuppressWarnings("unchecked")
    void processBookingCreated_happyPath() {
        UUID eventId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, bookingId, 1L, 2, "user-1", Instant.now());

        when(persistenceService.isAlreadyProcessed(eventId)).thenReturn(false);
        when(gatewayClient.charge(event)).thenReturn(new GatewayChargeResult(true, "PGW-12345678", null));

        processorService.processBookingCreated(event, "booking.created");

        verify(persistenceService).savePaymentAndMarkProcessed(
                event, "booking.created", "COMPLETED", "PGW-12345678", null
        );
        ArgumentCaptor<ProducerRecord<String, String>> recordCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(recordCaptor.capture());
        assertThat(recordCaptor.getValue().topic()).isEqualTo("payment.completed");
        assertThat(recordCaptor.getValue().key()).isEqualTo(bookingId.toString());
    }

    @Test
    @DisplayName("Idempotency case: already processed eventId is skipped without calling gateway or Kafka")
    void processBookingCreated_duplicateEventSkipped() {
        UUID eventId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, UUID.randomUUID(), 1L, 2, "user-1", Instant.now());

        when(persistenceService.isAlreadyProcessed(eventId)).thenReturn(true);

        processorService.processBookingCreated(event, "booking.created");

        verify(gatewayClient, never()).charge(any());
        verify(persistenceService, never()).savePaymentAndMarkProcessed(any(), any(), any(), any(), any());
        verify(kafkaTemplate, never()).send(any(ProducerRecord.class));
    }

    @Test
    @DisplayName("Edge case: declined payment publishes payment.failed so booking-service can restore quota")
    @SuppressWarnings("unchecked")
    void processBookingCreated_declinedPublishesFailedEvent() {
        UUID eventId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, bookingId, 1L, 12, "user-1", Instant.now());

        when(persistenceService.isAlreadyProcessed(eventId)).thenReturn(false);
        when(gatewayClient.charge(event)).thenReturn(new GatewayChargeResult(false, null, "Card declined"));

        processorService.processBookingCreated(event, "booking.created");

        verify(persistenceService).savePaymentAndMarkProcessed(
                event, "booking.created", "FAILED", null, "Card declined"
        );
        ArgumentCaptor<ProducerRecord<String, String>> recordCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(recordCaptor.capture());
        assertThat(recordCaptor.getValue().topic()).isEqualTo("payment.failed");
    }

    @Test
    @DisplayName("Error case: gateway timeout propagates exception to trigger Kafka Retry + DLT")
    void processBookingCreated_gatewayUnavailableThrowsForRetry() {
        UUID eventId = UUID.randomUUID();
        BookingCreatedEvent event = new BookingCreatedEvent(eventId, UUID.randomUUID(), 1L, 19, "user-1", Instant.now());

        when(persistenceService.isAlreadyProcessed(eventId)).thenReturn(false);
        when(gatewayClient.charge(event)).thenThrow(new PaymentGatewayUnavailableException("Gateway timeout"));

        assertThatThrownBy(() -> processorService.processBookingCreated(event, "booking.created"))
                .isInstanceOf(PaymentGatewayUnavailableException.class);

        verify(persistenceService, never()).savePaymentAndMarkProcessed(any(), any(), any(), any(), any());
        verify(kafkaTemplate, never()).send(any(ProducerRecord.class));
    }

    @Test
    @DisplayName("Unauthorized/IDOR case: user cannot inspect another user's payment")
    void getPaymentByBookingIdForUser_idorBlocked() {
        UUID bookingId = UUID.randomUUID();
        PaymentEntity entity = new PaymentEntity(
                UUID.randomUUID(), UUID.randomUUID(), bookingId, "user-1", 1L, 2, "COMPLETED", "PGW-1", null
        );
        when(paymentRepository.findByBookingId(bookingId)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> processorService.getPaymentByBookingIdForUser("user-2", bookingId))
                .isInstanceOf(UnauthorizedPaymentAccessException.class);
    }

    @Test
    @DisplayName("Error case: unknown bookingId throws PaymentNotFoundException")
    void getPaymentByBookingIdForUser_notFound() {
        UUID bookingId = UUID.randomUUID();
        when(paymentRepository.findByBookingId(eq(bookingId))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> processorService.getPaymentByBookingIdForUser("user-1", bookingId))
                .isInstanceOf(PaymentNotFoundException.class);
    }
}
