package com.ticketing.notification.repository;

import com.ticketing.notification.entity.NotificationLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLogEntity, UUID> {
    boolean existsByEventId(UUID eventId);
    List<NotificationLogEntity> findByUserIdOrderBySentAtDesc(String userId);
}
