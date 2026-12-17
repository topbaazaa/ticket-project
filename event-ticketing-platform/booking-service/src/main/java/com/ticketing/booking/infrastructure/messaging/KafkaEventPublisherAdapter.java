package com.ticketing.booking.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketing.booking.application.port.out.EventPublisherPort;
import com.ticketing.booking.domain.model.BookingCreatedEvent;
import com.ticketing.booking.infrastructure.persistence.entity.OutboxEventEntity;
import com.ticketing.booking.infrastructure.persistence.repository.OutboxEventJpaRepository;
import com.ticketing.booking.infrastructure.web.config.RequestIdMdcFilter;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;

@Component
public class KafkaEventPublisherAdapter implements EventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisherAdapter.class);

    private final ApplicationEventPublisher applicationEventPublisher;
    private final OutboxEventJpaRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String bookingCreatedTopic;

    public KafkaEventPublisherAdapter(ApplicationEventPublisher applicationEventPublisher,
                                      OutboxEventJpaRepository outboxRepository,
                                      KafkaTemplate<String, String> kafkaTemplate,
                                      ObjectMapper objectMapper,
                                      @Value("${app.kafka.topics.booking-created:booking.created}") String bookingCreatedTopic) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.bookingCreatedTopic = bookingCreatedTopic;
    }

    @Override
    public void publishBookingCreated(BookingCreatedEvent event) {
        try {
            String payloadJson = objectMapper.writeValueAsString(event);
            // บันทึก Outbox Event ใน Transaction เดียวกับการสร้าง Booking เพื่อให้ข้อมูลสอดคล้องกัน (Transactional Outbox)
            outboxRepository.save(new OutboxEventEntity(
                    event.eventId(),
                    "BOOKING",
                    event.bookingId().toString(),
                    bookingCreatedTopic,
                    payloadJson
            ));
            String requestId = MDC.get(RequestIdMdcFilter.MDC_REQUEST_ID_KEY);
            // ยิง Spring ApplicationEvent เพื่อให้ Listener ส่งเข้า Kafka หลัง DB Commit สำเร็จเท่านั้น
            applicationEventPublisher.publishEvent(new BookingCreatedApplicationEvent(event, requestId));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize BookingCreatedEvent", ex);
        }
    }

    // ส่ง Event เข้า Kafka เฉพาะช่วง AFTER_COMMIT เพื่อป้องกัน Ghost Event กรณี DB Rollback
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendToKafkaAfterCommit(BookingCreatedApplicationEvent appEvent) {
        BookingCreatedEvent event = appEvent.payload();
        try {
            String payloadJson = objectMapper.writeValueAsString(event);
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    bookingCreatedTopic,
                    event.bookingId().toString(),
                    payloadJson
            );
            if (appEvent.requestId() != null && !appEvent.requestId().isBlank()) {
                record.headers().add(
                        RequestIdMdcFilter.REQUEST_ID_HEADER,
                        appEvent.requestId().getBytes(StandardCharsets.UTF_8)
                );
            }
            kafkaTemplate.send(record).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish booking.created eventId={} bookingId={}",
                            event.eventId(), event.bookingId(), ex);
                } else {
                    log.info("Published Kafka event topic={} eventId={} bookingId={} partition={}",
                            bookingCreatedTopic,
                            event.eventId(),
                            event.bookingId(),
                            result.getRecordMetadata().partition());
                }
            });

            outboxRepository.findById(event.eventId()).ifPresent(outbox -> {
                outbox.markPublished();
                outboxRepository.save(outbox);
            });
        } catch (Exception ex) {
            log.error("Error publishing after-commit eventId={} bookingId={}",
                    event.eventId(), event.bookingId(), ex);
        }
    }
}
