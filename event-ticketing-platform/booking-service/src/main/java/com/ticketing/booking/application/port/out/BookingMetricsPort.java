package com.ticketing.booking.application.port.out;

import java.util.function.Supplier;

public interface BookingMetricsPort {

    void incrementBookingCreated(String strategy);

    void incrementBookingFailed(String reason);

    void incrementIdempotentHit();

    void incrementOptimisticRetry();

    <T> T recordBookingCreation(String strategy, Supplier<T> action);
}
