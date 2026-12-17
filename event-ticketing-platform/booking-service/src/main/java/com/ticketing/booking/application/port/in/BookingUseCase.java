package com.ticketing.booking.application.port.in;

import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import com.ticketing.booking.domain.model.PaymentResultEvent;
import com.ticketing.booking.domain.model.ZoneOrderLine;

import java.util.List;
import java.util.UUID;

public interface BookingUseCase {

    Booking createBookingAtomic(String currentUserId, Long zoneId, int qty, String rawIdempotencyKey);

    List<Booking> createBookingPessimistic(String currentUserId, List<ZoneOrderLine> orderLines, String rawIdempotencyKey);

    Booking updateBookingStatusOptimistic(String currentUserId, UUID bookingId, BookingStatus targetStatus);

    Booking getBookingForUser(String currentUserId, UUID bookingId);

    List<Booking> listBookingsForUser(String currentUserId);

    void handlePaymentResult(PaymentResultEvent paymentResult);
}
