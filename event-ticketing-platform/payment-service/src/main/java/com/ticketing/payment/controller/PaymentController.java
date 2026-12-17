package com.ticketing.payment.controller;

import com.ticketing.payment.config.OpenApiConfig;
import com.ticketing.payment.dto.PaymentDtos.PaymentResponse;
import com.ticketing.payment.service.PaymentProcessorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
@Tag(name = "Payments", description = "ตรวจสอบสถานะการชำระเงินที่ประมวลผลจาก Kafka (payment-group)")
public class PaymentController {

    private final PaymentProcessorService paymentProcessorService;

    public PaymentController(PaymentProcessorService paymentProcessorService) {
        this.paymentProcessorService = paymentProcessorService;
    }

    @GetMapping("/me")
    @Operation(summary = "ดูประวัติการชำระเงินของตนเอง", description = "ดึง currentUserId จาก JWT เพื่อป้องกัน IDOR")
    public List<PaymentResponse> listMyPayments(Authentication authentication) {
        return paymentProcessorService.listPaymentsForUser(authentication.getName());
    }

    @GetMapping("/booking/{bookingId}")
    @Operation(summary = "ดูผลการชำระเงินตาม bookingId (ป้องกัน IDOR)")
    public PaymentResponse getPaymentByBookingId(@PathVariable UUID bookingId, Authentication authentication) {
        return paymentProcessorService.getPaymentByBookingIdForUser(authentication.getName(), bookingId);
    }
}
