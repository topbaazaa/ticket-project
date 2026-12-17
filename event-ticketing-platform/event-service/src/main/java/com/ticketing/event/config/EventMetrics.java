package com.ticketing.event.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class EventMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter eventCreatedCounter;
    private final Counter eventZoneCreatedCounter;
    private final Counter eventErrorCounter;

    public EventMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        // ใช้เฉพาะ Tag ที่มี Cardinality ต่ำ (ห้ามใส่ userId หรือ eventId เป็น Tag เพื่อป้องกัน Memory/Metric ระเบิด)
        this.eventCreatedCounter = Counter.builder("event.created.total")
                .description("Total number of events created")
                .register(meterRegistry);
        this.eventZoneCreatedCounter = Counter.builder("event.zone.created.total")
                .description("Total number of ticket zones created")
                .register(meterRegistry);
        this.eventErrorCounter = Counter.builder("event.error.total")
                .description("Total number of event service domain errors")
                .register(meterRegistry);
    }

    public void incrementEventCreated() {
        eventCreatedCounter.increment();
    }

    public void incrementZoneCreated() {
        eventZoneCreatedCounter.increment();
    }

    public void incrementError(String reason) {
        eventErrorCounter.increment();
        Counter.builder("event.error.by_reason")
                .tag("reason", reason)
                .register(meterRegistry)
                .increment();
    }

    public <T> T recordOperation(String operation, Supplier<T> action) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            return action.get();
        } catch (RuntimeException ex) {
            outcome = "error";
            throw ex;
        } finally {
            sample.stop(Timer.builder("event.operation.duration")
                    .description("Duration of event service operations")
                    .tag("operation", operation)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }
}
