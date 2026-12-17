package com.ticketing.notification.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class NotificationMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter sentCounter;
    private final Counter duplicateCounter;

    public NotificationMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        // ใช้เฉพาะ Tag ที่มี Cardinality ต่ำ (eventType, channel — ห้ามใช้ userId หรือ bookingId)
        this.sentCounter = Counter.builder("notification.sent.total")
                .description("Total number of notifications dispatched")
                .register(meterRegistry);
        this.duplicateCounter = Counter.builder("notification.duplicate.skipped.total")
                .description("Total number of duplicate notification events skipped")
                .register(meterRegistry);
    }

    public void incrementSent(String eventType, String channel) {
        sentCounter.increment();
        Counter.builder("notification.sent.by_type")
                .tag("eventType", eventType)
                .tag("channel", channel)
                .register(meterRegistry)
                .increment();
    }

    public void incrementDuplicateSkipped() {
        duplicateCounter.increment();
    }

    public <T> T recordDispatch(String eventType, Supplier<T> action) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            return action.get();
        } catch (RuntimeException ex) {
            outcome = "error";
            throw ex;
        } finally {
            sample.stop(Timer.builder("notification.dispatch.duration")
                    .description("Duration of notification dispatch")
                    .tag("eventType", eventType)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }
}
