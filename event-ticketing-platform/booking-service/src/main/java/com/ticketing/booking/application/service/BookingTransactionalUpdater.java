package com.ticketing.booking.application.service;

import com.ticketing.booking.application.port.out.BookingRepositoryPort;
import com.ticketing.booking.application.port.out.QuotaPort;
import com.ticketing.booking.domain.exception.BookingNotFoundException;
import com.ticketing.booking.domain.exception.UnauthorizedBookingAccessException;
import com.ticketing.booking.domain.model.Booking;
import com.ticketing.booking.domain.model.BookingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Bean ชั้นในที่ครอบ @Transactional สำหรับอัปเดตสถานะการจองด้วย Optimistic Locking (@Version)
 * แยกออกจาก BookingOptimisticRetryService เพื่อให้ @Retryable อยู่นอก @Transactional อย่างแท้จริง
 */
@Service
public class BookingTransactionalUpdater {

    private static final Logger log = LoggerFactory.getLogger(BookingTransactionalUpdater.class);

    private final BookingRepositoryPort bookingRepositoryPort;
    private final QuotaPort quotaPort;

    public BookingTransactionalUpdater(BookingRepositoryPort bookingRepositoryPort, QuotaPort quotaPort) {
        this.bookingRepositoryPort = bookingRepositoryPort;
        this.quotaPort = quotaPort;
    }

    @Transactional
    public Booking updateStatusInNewTransaction(String currentUserId, UUID bookingId, BookingStatus targetStatus) {
        Booking existing = bookingRepositoryPort.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));

        // ป้องกัน IDOR: ตรวจสอบสิทธิ์ความเป็นเจ้าของ Booking จาก currentUserId ใน SecurityContext
        if (currentUserId != null && !existing.userId().equals(currentUserId)) {
            throw new UnauthorizedBookingAccessException("User is not authorized to modify booking id=" + bookingId);
        }

        if (existing.status() == targetStatus) {
            return existing;
        }

        Booking updated = bookingRepositoryPort.updateStatusWithOptimisticLock(bookingId, targetStatus);

        // หากเปลี่ยนสถานะเป็น CANCELLED จากสถานะที่ยังไม่ถูกยกเลิก ให้คืนโควตาที่นั่งกลับเข้าโซน
        if (targetStatus == BookingStatus.CANCELLED && existing.status() != BookingStatus.CANCELLED) {
            quotaPort.restoreQuota(existing.zoneId(), existing.qty());
            log.info("Quota restored after cancellation bookingId={} zoneId={} qty={}",
                    bookingId, existing.zoneId(), existing.qty());
        }

        log.info("Booking status updated optimistically bookingId={} from={} to={} version={}",
                updated.id(), existing.status(), updated.status(), updated.version());
        return updated;
    }
}
