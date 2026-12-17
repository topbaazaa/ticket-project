package com.ticketing.booking.application.service;

import com.ticketing.booking.application.port.out.BookingMetricsPort;
import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * วาง @Retryable อยู่นอก @Transactional โดยเรียกผ่าน Bean แยก (BookingTransactionalUpdater)
 * เพื่อให้ทุกครั้งที่เกิด OptimisticLockingFailureException ระบบจะเปิด Transaction ใหม่และโหลด @Version ล่าสุดจาก DB
 */
@Service
public class BookingOptimisticRetryService {

    private static final Logger log = LoggerFactory.getLogger(BookingOptimisticRetryService.class);

    private final BookingTransactionalUpdater transactionalUpdater;
    private final BookingMetricsPort metricsPort;

    public BookingOptimisticRetryService(BookingTransactionalUpdater transactionalUpdater,
                                         BookingMetricsPort metricsPort) {
        this.transactionalUpdater = transactionalUpdater;
        this.metricsPort = metricsPort;
    }

    @Retryable(
            retryFor = {OptimisticLockingFailureException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public Booking updateStatusWithRetry(String currentUserId, UUID bookingId, BookingStatus targetStatus) {
        try {
            return transactionalUpdater.updateStatusInNewTransaction(currentUserId, bookingId, targetStatus);
        } catch (OptimisticLockingFailureException ex) {
            metricsPort.incrementOptimisticRetry();
            log.warn("Optimistic lock conflict detected on bookingId={}, retrying in a fresh transaction", bookingId);
            throw ex;
        }
    }

    @Recover
    public Booking recoverOptimisticFailure(OptimisticLockingFailureException ex,
                                            String currentUserId,
                                            UUID bookingId,
                                            BookingStatus targetStatus) {
        metricsPort.incrementBookingFailed("optimistic_lock_exhausted");
        log.error("Optimistic lock retries exhausted for bookingId={} targetStatus={}", bookingId, targetStatus);
        throw ex;
    }
}
