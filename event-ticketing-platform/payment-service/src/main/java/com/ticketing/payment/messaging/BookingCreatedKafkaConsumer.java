package com.ticketing.payment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.payment.config.PaymentMetrics;
import com.ticketing.payment.config.RequestIdMdcFilter;
import com.ticketing.payment.dto.PaymentDtos.BookingCreatedEvent;
import com.ticketing.payment.service.PaymentProcessorService;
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
public class BookingCreatedKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(BookingCreatedKafkaConsumer.class);

    private final PaymentProcessorService paymentProcessorService;
    private final PaymentMetrics paymentMetrics;
    private final ObjectMapper objectMapper;

    public BookingCreatedKafkaConsumer(PaymentProcessorService paymentProcessorService,
                                       PaymentMetrics paymentMetrics,
                                       ObjectMapper objectMapper) {
        this.paymentProcessorService = paymentProcessorService;
        this.paymentMetrics = paymentMetrics;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.booking-created:booking.created}",
            groupId = "${spring.kafka.consumer.group-id:payment-group}"
    )
    public void onBookingCreated(ConsumerRecord<String, String> record) throws Exception {
        String requestId = extractRequestId(record);
        MDC.put(RequestIdMdcFilter.MDC_REQUEST_ID_KEY, requestId);
        try {
            BookingCreatedEvent event = objectMapper.readValue(record.value(), BookingCreatedEvent.class);
            log.info("Received booking.created in payment-group eventId={} bookingId={} partition={} offset={}",
                    event.eventId(), event.bookingId(), record.partition(), record.offset());
            paymentProcessorService.processBookingCreated(event, record.topic());
        } finally {
            // ล้าง MDC ใน finally เสมอ
            MDC.remove(RequestIdMdcFilter.MDC_REQUEST_ID_KEY);
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.booking-created-dlt:booking.created.dlt}",
            groupId = "payment-dlt-monitor-group"
    )
    public void onDeadLetterMessage(ConsumerRecord<String, String> record) {
        String requestId = extractRequestId(record);
        MDC.put(RequestIdMdcFilter.MDC_REQUEST_ID_KEY, requestId);
        try {
            paymentMetrics.incrementDltReceived();
            log.error("Dead Letter Topic message received topic={} key={} partition={} offset={}",
                    record.topic(), record.key(), record.partition(), record.offset());
        } finally {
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
