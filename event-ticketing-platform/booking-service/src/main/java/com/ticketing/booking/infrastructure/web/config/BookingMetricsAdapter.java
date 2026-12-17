package com.ticketing.booking.infrastructure.web.config;

import com.ticketing.booking.application.port.out.BookingMetricsPort;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class BookingMetricsAdapter implements BookingMetricsPort {

    private final MeterRegistry meterRegistry;
    private final Counter bookingCreatedCounter;
    private final Counter bookingFailedCounter;
    private final Counter idempotentHitCounter;
    private final Counter optimisticRetryCounter;

    public BookingMetricsAdapter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        // ใช้เฉพาะ Tag ที่มี Cardinality ต่ำ (ห้ามใส่ userId หรือ bookingId เป็น Tag)
        this.bookingCreatedCounter = Counter.builder("booking.created.total")
                .description("Total number of bookings created")
                .register(meterRegistry);
        this.bookingFailedCounter = Counter.builder("booking.failed.total")
                .description("Total number of failed booking attempts")
                .register(meterRegistry);
        this.idempotentHitCounter = Counter.builder("booking.idempotent.hit.total")
                .description("Total number of deduplicated requests via Idempotency-Key")
                .register(meterRegistry);
        this.optimisticRetryCounter = Counter.builder("booking.optimistic.retry.total")
                .description("Total number of optimistic lock retries")
                .register(meterRegistry);
    }

    @Override
    public void incrementBookingCreated(String strategy) {
        bookingCreatedCounter.increment();
        Counter.builder("booking.created.by_strategy")
                .tag("strategy", strategy)
                .register(meterRegistry)
                .increment();
    }

    @Override
    public void incrementBookingFailed(String reason) {
        bookingFailedCounter.increment();
        Counter.builder("booking.failed.by_reason")
                .tag("reason", reason)
                .register(meterRegistry)
                .increment();
    }

    @Override
    public void incrementIdempotentHit() {
        idempotentHitCounter.increment();
    }

    @Override
    public void incrementOptimisticRetry() {
        optimisticRetryCounter.increment();
    }

    @Override
    public <T> T recordBookingCreation(String strategy, Supplier<T> action) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            return action.get();
        } catch (RuntimeException ex) {
            outcome = "error";
            throw ex;
        } finally {
            sample.stop(Timer.builder("booking.create.duration")
                    .description("Time spent creating bookings")
                    .tag("strategy", strategy)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }
}
