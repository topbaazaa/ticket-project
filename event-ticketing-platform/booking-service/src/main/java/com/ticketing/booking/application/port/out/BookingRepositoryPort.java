package com.ticketing.booking.application.port.out;

import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepositoryPort {

    Booking save(Booking booking);

    Optional<Booking> findById(UUID bookingId);

    List<Booking> findByUserId(String userId);

    Booking updateStatusWithOptimisticLock(UUID bookingId, BookingStatus newStatus);
}
