package com.ticketing.payment.service;

import com.ticketing.payment.dto.PaymentDtos.BookingCreatedEvent;
import com.ticketing.payment.exception.PaymentGatewayUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SimulatedPaymentGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(SimulatedPaymentGatewayClient.class);

    /**
     * จำลองการเรียก External Payment Gateway (ต้องเรียกนอก @Transactional เสมอ เพื่อไม่ให้ DB Connection/Lock ค้าง)
     * กติกาสำหรับทดลองเคสต่างๆ:
     * - qty == 19 -> จำลอง Gateway ล่มชั่วคราว (โยน PaymentGatewayUnavailableException เพื่อให้ Kafka Retry -> DLT)
     * - qty >= 10 -> จำลองบัตรไม่ผ่าน/วงเงินไม่พอ (ส่งผล FAILED เพื่อให้ booking-service คืนสต็อก)
     * - qty < 10  -> ชำระเงินสำเร็จ (COMPLETED)
     */
    public GatewayChargeResult charge(BookingCreatedEvent event) {
        log.info("Calling external payment gateway bookingId={} zoneId={} qty={}",
                event.bookingId(), event.zoneId(), event.qty());

        if (event.qty() == 19) {
            throw new PaymentGatewayUnavailableException(
                    "Simulated payment gateway timeout for bookingId=" + event.bookingId()
            );
        }

        if (event.qty() >= 10) {
            return new GatewayChargeResult(false, null, "Simulated card declined (qty >= 10)");
        }

        String reference = "PGW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new GatewayChargeResult(true, reference, null);
    }

    public record GatewayChargeResult(boolean approved, String gatewayReference, String failureReason) {
    }
}
