package com.ticketing.booking.application.port.out;

import com.ticketing.booking.domain.model.BookingCreatedEvent;

public interface EventPublisherPort {

    /**
     * บันทึก Outbox และกำหนดส่ง Event เข้า Kafka หลัง Transaction Commit (AFTER_COMMIT)
     */
    void publishBookingCreated(BookingCreatedEvent event);
}
