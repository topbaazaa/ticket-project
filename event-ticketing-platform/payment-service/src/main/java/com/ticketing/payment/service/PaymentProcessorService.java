package com.ticketing.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.payment.config.PaymentMetrics;
import com.ticketing.payment.config.RequestIdMdcFilter;
import com.ticketing.payment.dto.PaymentDtos.BookingCreatedEvent;
import com.ticketing.payment.dto.PaymentDtos.PaymentResponse;
import com.ticketing.payment.dto.PaymentDtos.PaymentResultEvent;
import com.ticketing.payment.entity.PaymentEntity;
import com.ticketing.payment.exception.PaymentNotFoundException;
import com.ticketing.payment.exception.UnauthorizedPaymentAccessException;
import com.ticketing.payment.repository.PaymentRepository;
import com.ticketing.payment.service.SimulatedPaymentGatewayClient.GatewayChargeResult;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Stateless Service: ไม่เก็บ Mutable State ใน Field ของ Bean
@Service
public class PaymentProcessorService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessorService.class);

    private final PaymentPersistenceService persistenceService;
    private final PaymentRepository paymentRepository;
    private final SimulatedPaymentGatewayClient gatewayClient;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final PaymentMetrics paymentMetrics;
    private final String paymentCompletedTopic;
    private final String paymentFailedTopic;

    public PaymentProcessorService(PaymentPersistenceService persistenceService,
                                   PaymentRepository paymentRepository,
                                   SimulatedPaymentGatewayClient gatewayClient,
                                   KafkaTemplate<String, String> kafkaTemplate,
                                   ObjectMapper objectMapper,
                                   PaymentMetrics paymentMetrics,
                                   @Value("${app.kafka.topics.payment-completed:payment.completed}") String paymentCompletedTopic,
                                   @Value("${app.kafka.topics.payment-failed:payment.failed}") String paymentFailedTopic) {
        this.persistenceService = persistenceService;
        this.paymentRepository = paymentRepository;
        this.gatewayClient = gatewayClient;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.paymentMetrics = paymentMetrics;
        this.paymentCompletedTopic = paymentCompletedTopic;
        this.paymentFailedTopic = paymentFailedTopic;
    }

    /**
     * เมธอดนี้จงใจไม่ใส่ @Transactional เพื่อให้การเรียก Payment Gateway ทำงานนอก DB Transaction
     * ลดโอกาสที่ Connection Pool เต็มหรือ DB Lock ค้างนาน
     */
    public void processBookingCreated(BookingCreatedEvent event, String sourceTopic) {
        // Idempotent Consumer Check: ตรวจ eventId ใน processed_events ก่อนประมวลผลทุกครั้ง
        if (persistenceService.isAlreadyProcessed(event.eventId())) {
            paymentMetrics.incrementDuplicateSkipped();
            log.info("Skipping duplicate Kafka eventId={} bookingId={}", event.eventId(), event.bookingId());
            return;
        }

        // เรียก External Payment Gateway นอก @Transactional
        GatewayChargeResult chargeResult = paymentMetrics.recordGatewayCall(() -> gatewayClient.charge(event));

        String status = chargeResult.approved() ? "COMPLETED" : "FAILED";
        try {
            persistenceService.savePaymentAndMarkProcessed(
                    event,
                    sourceTopic,
                    status,
                    chargeResult.gatewayReference(),
                    chargeResult.failureReason()
            );
        } catch (DataIntegrityViolationException ex) {
            // กรณีเกิด Race Condition จาก Consumer 2 ตัวอ่าน eventId เดียวกันพร้อมกัน -> ถือว่าประมวลผลแล้ว
            paymentMetrics.incrementDuplicateSkipped();
            log.info("Duplicate eventId={} detected on unique constraint; skipping", event.eventId());
            return;
        }

        PaymentResultEvent resultEvent = new PaymentResultEvent(
                UUID.randomUUID(),
                event.bookingId(),
                event.zoneId(),
                event.qty(),
                event.userId(),
                status,
                chargeResult.failureReason(),
                Instant.now()
        );

        String targetTopic = chargeResult.approved() ? paymentCompletedTopic : paymentFailedTopic;
        publishPaymentResult(targetTopic, resultEvent);

        if (chargeResult.approved()) {
            paymentMetrics.incrementPaymentCompleted();
            log.info("Payment completed bookingId={} ref={}", event.bookingId(), chargeResult.gatewayReference());
        } else {
            paymentMetrics.incrementPaymentFailed();
            log.warn("Payment failed bookingId={} reason={}", event.bookingId(), chargeResult.failureReason());
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listPaymentsForUser(String currentUserId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(currentUserId)
                .stream()
                .map(PaymentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByBookingIdForUser(String currentUserId, UUID bookingId) {
        PaymentEntity entity = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new PaymentNotFoundException(bookingId));

        // ป้องกัน IDOR: ตรวจสอบว่า Payment นี้เป็นของ currentUserId จาก JWT เท่านั้น
        if (!entity.getUserId().equals(currentUserId)) {
            throw new UnauthorizedPaymentAccessException(
                    "Access denied: payment for bookingId=" + bookingId + " does not belong to current user"
            );
        }
        return PaymentResponse.fromEntity(entity);
    }

    private void publishPaymentResult(String topic, PaymentResultEvent resultEvent) {
        try {
            String json = objectMapper.writeValueAsString(resultEvent);
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    topic,
                    resultEvent.bookingId().toString(),
                    json
            );
            String requestId = MDC.get(RequestIdMdcFilter.MDC_REQUEST_ID_KEY);
            if (requestId != null && !requestId.isBlank()) {
                record.headers().add(
                        RequestIdMdcFilter.REQUEST_ID_HEADER,
                        requestId.getBytes(StandardCharsets.UTF_8)
                );
            }
            kafkaTemplate.send(record);
            log.info("Published Kafka event topic={} eventId={} bookingId={} status={}",
                    topic, resultEvent.eventId(), resultEvent.bookingId(), resultEvent.status());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to publish payment result event", ex);
        }
    }
}
