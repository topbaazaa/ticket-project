package com.ticketing.payment.service;

import com.ticketing.payment.dto.PaymentDtos.BookingCreatedEvent;
import com.ticketing.payment.entity.PaymentEntity;
import com.ticketing.payment.entity.ProcessedEventEntity;
import com.ticketing.payment.repository.PaymentRepository;
import com.ticketing.payment.repository.ProcessedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * แยก DB Transaction ออกมาเป็น Bean สั้นๆ เฉพาะตอนบันทึกผล Payment + ตาราง processed_events
 * เพื่อให้การเรียก Payment Gateway ทำงานนอก @Transactional จริงๆ
 */
@Service
public class PaymentPersistenceService {

    private final ProcessedEventRepository processedEventRepository;
    private final PaymentRepository paymentRepository;

    public PaymentPersistenceService(ProcessedEventRepository processedEventRepository,
                                     PaymentRepository paymentRepository) {
        this.processedEventRepository = processedEventRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public boolean isAlreadyProcessed(UUID eventId) {
        return processedEventRepository.existsById(eventId);
    }

    @Transactional
    public PaymentEntity savePaymentAndMarkProcessed(BookingCreatedEvent event,
                                                     String topic,
                                                     String status,
                                                     String gatewayReference,
                                                     String failureReason) {
        processedEventRepository.saveAndFlush(new ProcessedEventEntity(event.eventId(), topic));
        PaymentEntity payment = new PaymentEntity(
                UUID.randomUUID(),
                event.eventId(),
                event.bookingId(),
                event.userId(),
                event.zoneId(),
                event.qty(),
                status,
                gatewayReference,
                failureReason
        );
        return paymentRepository.saveAndFlush(payment);
    }
}
