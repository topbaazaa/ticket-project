package com.ticketing.booking.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.booking.application.port.in.BookingUseCase;
import com.ticketing.booking.domain.model.PaymentResultEvent;
import com.ticketing.booking.infrastructure.web.config.RequestIdMdcFilter;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class PaymentResultKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentResultKafkaConsumer.class);

    private final BookingUseCase bookingUseCase;
    private final ObjectMapper objectMapper;

    public PaymentResultKafkaConsumer(BookingUseCase bookingUseCase, ObjectMapper objectMapper) {
        this.bookingUseCase = bookingUseCase;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {"${app.kafka.topics.payment-completed:payment.completed}", "${app.kafka.topics.payment-failed:payment.failed}"},
            groupId = "${spring.kafka.consumer.group-id:booking-payment-group}"
    )
    public void onPaymentResult(ConsumerRecord<String, String> record) {
        String requestId = extractRequestId(record);
        MDC.put(RequestIdMdcFilter.MDC_REQUEST_ID_KEY, requestId);
        try {
            PaymentResultEvent event = objectMapper.readValue(record.value(), PaymentResultEvent.class);
            log.info("Received payment result topic={} eventId={} bookingId={} status={}",
                    record.topic(), event.eventId(), event.bookingId(), event.status());
            bookingUseCase.handlePaymentResult(event);
        } catch (Exception ex) {
            log.error("Failed to process payment result topic={} key={}", record.topic(), record.key(), ex);
            throw new IllegalStateException("Failed to process payment result event", ex);
        } finally {
            // ล้าง MDC ใน finally เสมอเพื่อไม่ให้ requestId ค้างอยู่บน Kafka Consumer Thread
            MDC.remove(RequestIdMdcFilter.MDC_REQUEST_ID_KEY);
        }
    }

    private String extractRequestId(ConsumerRecord<String, String> record) {
        Header header = record.headers().lastHeader(RequestIdMdcFilter.REQUEST_ID_HEADER);
        if (header != null && header.value() != null && header.value().length > 0) {
            return new String(header.value(), StandardCharsets.UTF_8);
        }
        return UUID.randomUUID().toString();
    }
}
