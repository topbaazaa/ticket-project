package com.ticketing.payment.repository;

import com.ticketing.payment.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {
    Optional<PaymentEntity> findByBookingId(UUID bookingId);
    List<PaymentEntity> findByUserIdOrderByCreatedAtDesc(String userId);
}
