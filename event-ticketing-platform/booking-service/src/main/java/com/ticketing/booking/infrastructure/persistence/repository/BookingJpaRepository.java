package com.ticketing.booking.infrastructure.persistence.repository;

import com.ticketing.booking.infrastructure.persistence.entity.BookingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BookingJpaRepository extends JpaRepository<BookingEntity, UUID> {
    List<BookingEntity> findByUserIdOrderByCreatedAtDesc(String userId);
}
