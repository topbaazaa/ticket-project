package com.ticketing.booking.domain.exception;

public class InsufficientQuotaException extends RuntimeException {
    public InsufficientQuotaException(Long zoneId, int requestedQty) {
        super("Insufficient remaining tickets in zoneId=" + zoneId + " for qty=" + requestedQty);
    }
}
