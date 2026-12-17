package com.ticketing.payment.exception;

import java.util.UUID;

public class PaymentNotFoundException extends RuntimeException {
    public PaymentNotFoundException(UUID bookingId) {
        super("Payment not found for bookingId=" + bookingId);
    }
}
