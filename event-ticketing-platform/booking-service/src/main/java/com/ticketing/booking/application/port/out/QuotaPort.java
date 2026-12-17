package com.ticketing.booking.application.port.out;

import com.ticketing.booking.domain.model.ZoneOrderLine;

import java.util.List;

public interface QuotaPort {

    /**
     * ตัดโควตาด้วย Atomic SQL (UPDATE ... WHERE id = :zoneId AND remaining >= :qty)
     */
    boolean deductAtomic(Long zoneId, int qty);

    /**
     * ล็อกแถวแบบ Pessimistic (SELECT ... FOR UPDATE) โดยเรียงลำดับ zoneId ก่อนล็อกเพื่อป้องกัน Deadlock แล้วค่อยตัดโควตา
     */
    void deductWithPessimisticLockOrdered(List<ZoneOrderLine> orderLines);

    /**
     * คืนโควตาที่นั่งเมื่อชำระเงินไม่สำเร็จหรือยกเลิกการจอง
     */
    void restoreQuota(Long zoneId, int qty);
}
