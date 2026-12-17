package com.ticketing.payment.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class PaymentMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter completedCounter;
    private final Counter failedCounter;
    private final Counter duplicateSkippedCounter;
    private final Counter dltCounter;

    public PaymentMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        // ใช้เฉพาะ Low-Cardinality Metrics (ห้ามใส่ userId/bookingId เป็น Tag)
        this.completedCounter = Counter.builder("payment.completed.total")
                .description("Total number of completed payments")
                .register(meterRegistry);
        this.failedCounter = Counter.builder("payment.failed.total")
                .description("Total number of declined/failed payments")
                .register(meterRegistry);
        this.duplicateSkippedCounter = Counter.builder("payment.duplicate.skipped.total")
                .description("Total number of duplicate Kafka events skipped by Idempotent Consumer")
                .register(meterRegistry);
        this.dltCounter = Counter.builder("payment.dlt.total")
                .description("Total number of events routed to booking.created.dlt")
                .register(meterRegistry);
    }

    public void incrementPaymentCompleted() {
        completedCounter.increment();
    }

    public void incrementPaymentFailed() {
        failedCounter.increment();
    }

    public void incrementDuplicateSkipped() {
        duplicateSkippedCounter.increment();
    }

    public void incrementDltReceived() {
        dltCounter.increment();
    }

    public <T> T recordGatewayCall(Supplier<T> action) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            return action.get();
        } catch (RuntimeException ex) {
            outcome = "error";
            throw ex;
        } finally {
            sample.stop(Timer.builder("payment.gateway.duration")
                    .description("Duration of external payment gateway call")
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }
}
