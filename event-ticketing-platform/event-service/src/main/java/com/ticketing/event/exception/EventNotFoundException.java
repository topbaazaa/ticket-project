package com.ticketing.event.exception;

public class EventNotFoundException extends RuntimeException {
    public EventNotFoundException(Long eventId) {
        super("Event not found: id=" + eventId);
    }
}
