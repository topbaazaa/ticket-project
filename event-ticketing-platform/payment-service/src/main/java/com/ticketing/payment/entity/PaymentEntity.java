package com.ticketing.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class PaymentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true, updatable = false)
    private UUID eventId;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "zone_id", nullable = false)
    private Long zoneId;

    @Column(name = "qty", nullable = false)
    private int qty;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "gateway_reference", length = 100)
    private String gatewayReference;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected PaymentEntity() {
    }

    public PaymentEntity(UUID id,
                         UUID eventId,
                         UUID bookingId,
                         String userId,
                         Long zoneId,
                         int qty,
                         String status,
                         String gatewayReference,
                         String failureReason) {
        this.id = id;
        this.eventId = eventId;
        this.bookingId = bookingId;
        this.userId = userId;
        this.zoneId = zoneId;
        this.qty = qty;
        this.status = status;
        this.gatewayReference = gatewayReference;
        this.failureReason = failureReason;
        this.createdAt = OffsetDateTime.now();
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

    public Long getZoneId() {
        return zoneId;
    }

    public int getQty() {
        return qty;
    }

    public String getStatus() {
        return status;
    }

    public String getGatewayReference() {
        return gatewayReference;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
