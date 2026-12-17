package com.ticketing.booking.infrastructure.messaging;

import com.ticketing.booking.domain.model.BookingCreatedEvent;

public record BookingCreatedApplicationEvent(
        BookingCreatedEvent payload,
        String requestId
) {
}
