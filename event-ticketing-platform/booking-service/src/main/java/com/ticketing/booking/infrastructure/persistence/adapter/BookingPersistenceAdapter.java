package com.ticketing.booking.infrastructure.persistence.adapter;

import com.ticketing.booking.application.port.out.BookingRepositoryPort;
import com.ticketing.booking.domain.exception.BookingNotFoundException;
import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import com.ticketing.booking.infrastructure.persistence.entity.BookingEntity;
import com.ticketing.booking.infrastructure.persistence.repository.BookingJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class BookingPersistenceAdapter implements BookingRepositoryPort {

    private final BookingJpaRepository jpaRepository;

    public BookingPersistenceAdapter(BookingJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Booking save(Booking booking) {
        BookingEntity entity = new BookingEntity(
                booking.id(),
                booking.userId(),
                booking.zoneId(),
                booking.qty(),
                booking.status(),
                booking.lockingStrategy(),
                booking.createdAt(),
                booking.updatedAt()
        );
        BookingEntity saved = jpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Booking> findById(UUID bookingId) {
        return jpaRepository.findById(bookingId).map(this::toDomain);
    }

    @Override
    public List<Booking> findByUserId(String userId) {
        return jpaRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Booking updateStatusWithOptimisticLock(UUID bookingId, BookingStatus newStatus) {
        BookingEntity entity = jpaRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        entity.setStatus(newStatus);
        // saveAndFlush จะตรวจ @Version ทันที หากมี Transaction อื่นแก้ไขตัดหน้าจะโยน ObjectOptimisticLockingFailureException
        BookingEntity saved = jpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    private Booking toDomain(BookingEntity entity) {
        return new Booking(
                entity.getId(),
                entity.getUserId(),
                entity.getZoneId(),
                entity.getQty(),
                entity.getStatus(),
                entity.getLockingStrategy(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
