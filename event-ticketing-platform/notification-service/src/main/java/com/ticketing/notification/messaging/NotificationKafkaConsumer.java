package com.ticketing.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.notification.config.RequestIdMdcFilter;
import com.ticketing.notification.dto.NotificationDtos.BookingCreatedEvent;
import com.ticketing.notification.dto.NotificationDtos.PaymentResultEvent;
import com.ticketing.notification.service.NotificationService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Fan-out Consumer: ตั้ง group.id = "notification-group" แยกจาก "payment-group"
 * ทำให้ทั้ง payment-service และ notification-service ได้รับ Event จาก Topic booking.created พร้อมกันโดยไม่แย่ง Offset กัน
 */
@Component
public class NotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public NotificationKafkaConsumer(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.booking-created:booking.created}",
            groupId = "${spring.kafka.consumer.group-id:notification-group}"
    )
    public void onBookingCreated(ConsumerRecord<String, String> record) throws Exception {
        String requestId = extractRequestId(record);
        MDC.put(RequestIdMdcFilter.MDC_REQUEST_ID_KEY, requestId);
        try {
            BookingCreatedEvent event = objectMapper.readValue(record.value(), BookingCreatedEvent.class);
            log.info("Received booking.created in notification-group (fan-out) eventId={} bookingId={} offset={}",
                    event.eventId(), event.bookingId(), record.offset());
            notificationService.handleBookingCreated(event);
        } finally {
            // ล้าง MDC ใน finally เสมอ
            MDC.remove(RequestIdMdcFilter.MDC_REQUEST_ID_KEY);
        }
    }

    @KafkaListener(
            topics = {"${app.kafka.topics.payment-completed:payment.completed}", "${app.kafka.topics.payment-failed:payment.failed}"},
            groupId = "${spring.kafka.consumer.group-id:notification-group}"
    )
    public void onPaymentResult(ConsumerRecord<String, String> record) throws Exception {
        String requestId = extractRequestId(record);
        MDC.put(RequestIdMdcFilter.MDC_REQUEST_ID_KEY, requestId);
        try {
            PaymentResultEvent event = objectMapper.readValue(record.value(), PaymentResultEvent.class);
            log.info("Received payment event in notification-group topic={} eventId={} bookingId={} status={}",
                    record.topic(), event.eventId(), event.bookingId(), event.status());
            notificationService.handlePaymentResult(event);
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
