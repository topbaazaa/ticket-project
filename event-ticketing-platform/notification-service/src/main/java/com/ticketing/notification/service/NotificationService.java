package com.ticketing.notification.service;

import com.ticketing.notification.config.NotificationMetrics;
import com.ticketing.notification.dto.NotificationDtos.BookingCreatedEvent;
import com.ticketing.notification.dto.NotificationDtos.NotificationResponse;
import com.ticketing.notification.dto.NotificationDtos.PaymentResultEvent;
import com.ticketing.notification.dto.NotificationDtos.SendTestNotificationRequest;
import com.ticketing.notification.entity.NotificationLogEntity;
import com.ticketing.notification.exception.NotificationNotFoundException;
import com.ticketing.notification.exception.UnauthorizedNotificationAccessException;
import com.ticketing.notification.repository.NotificationLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

// Stateless Service: ไม่เก็บ Mutable State ใน Field ของ Singleton Bean
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationLogRepository repository;
    private final NotificationMetrics metrics;

    public NotificationService(NotificationLogRepository repository, NotificationMetrics metrics) {
        this.repository = repository;
        this.metrics = metrics;
    }

    @Transactional
    public void handleBookingCreated(BookingCreatedEvent event) {
        metrics.recordDispatch("BOOKING_CREATED", () -> {
            if (repository.existsByEventId(event.eventId())) {
                metrics.incrementDuplicateSkipped();
                log.info("Skipping duplicate notification eventId={} type=BOOKING_CREATED", event.eventId());
                return null;
            }

            String subject = "Booking Received — Pending Payment";
            String summary = "Reserved " + event.qty() + " ticket(s) in zone #" + event.zoneId()
                    + ". Awaiting payment confirmation.";

            NotificationLogEntity saved = repository.save(new NotificationLogEntity(
                    UUID.randomUUID(),
                    event.eventId(),
                    event.bookingId(),
                    event.userId(),
                    "BOOKING_CREATED",
                    "EMAIL",
                    subject,
                    summary
            ));

            metrics.incrementSent("BOOKING_CREATED", "EMAIL");
            // Parameterized SLF4J Logging: ห้าม Log ข้อมูลลับ (เช่น token, email จริง, เลขบัตร)
            log.info("Dispatched notification id={} type={} bookingId={} channel={}",
                    saved.getId(), saved.getEventType(), saved.getBookingId(), saved.getChannel());
            return saved;
        });
    }

    @Transactional
    public void handlePaymentResult(PaymentResultEvent event) {
        String eventType = "COMPLETED".equalsIgnoreCase(event.status()) ? "PAYMENT_COMPLETED" : "PAYMENT_FAILED";
        metrics.recordDispatch(eventType, () -> {
            if (repository.existsByEventId(event.eventId())) {
                metrics.incrementDuplicateSkipped();
                log.info("Skipping duplicate notification eventId={} type={}", event.eventId(), eventType);
                return null;
            }

            String subject = "PAYMENT_COMPLETED".equals(eventType)
                    ? "Payment Confirmed — Your E-Ticket Is Ready!"
                    : "Payment Declined — Booking Cancelled";
            String summary = "PAYMENT_COMPLETED".equals(eventType)
                    ? "Your booking for " + event.qty() + " ticket(s) in zone #" + event.zoneId() + " is confirmed."
                    : "Payment could not be processed (" + event.reason() + "). Reserved tickets were released.";

            NotificationLogEntity saved = repository.save(new NotificationLogEntity(
                    UUID.randomUUID(),
                    event.eventId(),
                    event.bookingId(),
                    event.userId(),
                    eventType,
                    "EMAIL",
                    subject,
                    summary
            ));

            metrics.incrementSent(eventType, "EMAIL");
            log.info("Dispatched notification id={} type={} bookingId={} channel={}",
                    saved.getId(), saved.getEventType(), saved.getBookingId(), saved.getChannel());
            return saved;
        });
    }

    @Transactional
    public NotificationResponse sendTestNotification(String currentUserId, SendTestNotificationRequest request) {
        return metrics.recordDispatch("MANUAL_TEST", () -> {
            String channel = request.channel().trim().toUpperCase();
            NotificationLogEntity saved = repository.save(new NotificationLogEntity(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    null,
                    currentUserId,
                    "MANUAL_TEST",
                    channel,
                    request.subject().trim(),
                    request.message().trim()
            ));
            metrics.incrementSent("MANUAL_TEST", channel);
            log.info("Dispatched test notification id={} channel={}", saved.getId(), channel);
            return NotificationResponse.fromEntity(saved);
        });
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForUser(String currentUserId) {
        return repository.findByUserIdOrderBySentAtDesc(currentUserId)
                .stream()
                .map(NotificationResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public NotificationResponse getByIdForUser(String currentUserId, UUID notificationId) {
        NotificationLogEntity entity = repository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        // ป้องกัน IDOR: ตรวจสอบความเป็นเจ้าของจาก currentUserId ใน SecurityContext
        if (!entity.getUserId().equals(currentUserId)) {
            throw new UnauthorizedNotificationAccessException(
                    "Access denied: notification id=" + notificationId + " does not belong to current user"
            );
        }
        return NotificationResponse.fromEntity(entity);
    }
}
