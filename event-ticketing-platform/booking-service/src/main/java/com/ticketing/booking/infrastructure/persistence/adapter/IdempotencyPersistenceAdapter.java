package com.ticketing.booking.infrastructure.persistence.adapter;

import com.ticketing.booking.application.port.out.IdempotencyPort;
import com.ticketing.booking.infrastructure.persistence.entity.IdempotencyKeyEntity;
import com.ticketing.booking.infrastructure.persistence.repository.IdempotencyKeyJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class IdempotencyPersistenceAdapter implements IdempotencyPort {

    private final IdempotencyKeyJpaRepository jpaRepository;

    public IdempotencyPersistenceAdapter(IdempotencyKeyJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<IdempotencyRecord> findByKey(UUID idempotencyKey) {
        return jpaRepository.findByIdempotencyKey(idempotencyKey)
                .map(e -> new IdempotencyRecord(e.getIdempotencyKey(), e.getUserId(), e.getBookingId()));
    }

    @Override
    public void save(UUID idempotencyKey, String userId, UUID bookingId) {
        jpaRepository.saveAndFlush(new IdempotencyKeyEntity(idempotencyKey, userId, bookingId));
    }
}
