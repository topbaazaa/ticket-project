package com.ticketing.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_logs")
public class NotificationLogEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true, updatable = false)
    private UUID eventId;

    @Column(name = "booking_id")
    private UUID bookingId;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "channel", nullable = false, length = 30)
    private String channel;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "message_summary", nullable = false, length = 500)
    private String messageSummary;

    @Column(name = "sent_at", nullable = false)
    private OffsetDateTime sentAt;

    protected NotificationLogEntity() {
    }

    public NotificationLogEntity(UUID id,
                                 UUID eventId,
                                 UUID bookingId,
                                 String userId,
                                 String eventType,
                                 String channel,
                                 String subject,
                                 String messageSummary) {
        this.id = id;
        this.eventId = eventId;
        this.bookingId = bookingId;
        this.userId = userId;
        this.eventType = eventType;
        this.channel = channel;
        this.subject = subject;
        this.messageSummary = messageSummary;
        this.sentAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getBookingId() {
        return bookingId;
    }

    public String getUserId() {
        return userId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getChannel() {
        return channel;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessageSummary() {
        return messageSummary;
    }

    public OffsetDateTime getSentAt() {
        return sentAt;
    }
}
