package com.ticketing.booking.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyPort {

    Optional<IdempotencyRecord> findByKey(UUID idempotencyKey);

    void save(UUID idempotencyKey, String userId, UUID bookingId);

    record IdempotencyRecord(UUID idempotencyKey, String userId, UUID bookingId) {
    }
}
