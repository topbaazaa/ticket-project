package com.ticketing.event.service;

import com.ticketing.event.config.EventMetrics;
import com.ticketing.event.dto.CreateEventRequest;
import com.ticketing.event.dto.EventResponse;
import com.ticketing.event.dto.EventResponse.EventDetailResponse;
import com.ticketing.event.dto.EventResponse.TicketZoneResponse;
import com.ticketing.event.exception.DuplicateZoneNameException;
import com.ticketing.event.exception.EventNotFoundException;
import com.ticketing.event.exception.UnauthorizedEventAccessException;
import com.ticketing.event.model.EventRecord;
import com.ticketing.event.model.EventStatus;
import com.ticketing.event.model.TicketZoneRecord;
import com.ticketing.event.repository.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// Stateless Service: ไม่เก็บ Mutable State ใน Field ของ Singleton Bean เพื่อให้ Thread-Safe
@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);

    private final EventRepository eventRepository;
    private final EventMetrics eventMetrics;

    public EventService(EventRepository eventRepository, EventMetrics eventMetrics) {
        this.eventRepository = eventRepository;
        this.eventMetrics = eventMetrics;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listEvents(EventStatus status, String keyword) {
        return eventMetrics.recordOperation("list_events", () -> {
            List<EventRecord> events = eventRepository.findAll(status, keyword);
            log.info("Fetched events count={} status={}", events.size(), status);
            return events.stream().map(this::toEventResponse).toList();
        });
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getEventDetail(Long eventId) {
        return eventMetrics.recordOperation("get_event_detail", () -> {
            EventRecord event = eventRepository.findById(eventId)
                    .orElseThrow(() -> {
                        eventMetrics.incrementError("event_not_found");
                        return new EventNotFoundException(eventId);
                    });
            List<TicketZoneResponse> zones = eventRepository.findZonesByEventId(eventId)
                    .stream()
                    .map(this::toZoneResponse)
                    .toList();
            return new EventDetailResponse(toEventResponse(event), zones);
        });
    }

    @Transactional
    public EventDetailResponse createEvent(CreateEventRequest request, String currentUserId) {
        return eventMetrics.recordOperation("create_event", () -> {
            EventRecord created = eventRepository.insertEvent(
                    request.title().trim(),
                    request.description(),
                    request.venue().trim(),
                    request.eventDate(),
                    EventStatus.PUBLISHED,
                    currentUserId
            );
            eventMetrics.incrementEventCreated();

            List<TicketZoneResponse> createdZones = new ArrayList<>();
            if (request.zones() != null) {
                for (CreateEventRequest.CreateTicketZoneRequest zoneReq : request.zones()) {
                    TicketZoneRecord zone = eventRepository.insertZone(
                            created.id(),
                            zoneReq.zoneName().trim(),
                            zoneReq.price(),
                            zoneReq.capacity()
                    );
                    eventMetrics.incrementZoneCreated();
                    createdZones.add(toZoneResponse(zone));
                }
            }

            log.info("Event created id={} zonesCount={}", created.id(), createdZones.size());
            return new EventDetailResponse(toEventResponse(created), createdZones);
        });
    }

    @Transactional
    public TicketZoneResponse addTicketZone(Long eventId,
                                            CreateEventRequest.CreateTicketZoneRequest request,
                                            String currentUserId) {
        return eventMetrics.recordOperation("add_zone", () -> {
            EventRecord event = eventRepository.findById(eventId)
                    .orElseThrow(() -> {
                        eventMetrics.incrementError("event_not_found");
                        return new EventNotFoundException(eventId);
                    });

            // ป้องกัน IDOR: ตรวจสอบสิทธิ์ความเป็นเจ้าของงานอีเวนต์จาก currentUserId ใน SecurityContext
            if (!event.createdBy().equals(currentUserId)) {
                eventMetrics.incrementError("unauthorized");
                throw new UnauthorizedEventAccessException(
                        "User is not authorized to modify event id=" + eventId
                );
            }

            String normalizedZoneName = request.zoneName().trim();
            if (eventRepository.existsZoneName(eventId, normalizedZoneName)) {
                eventMetrics.incrementError("duplicate_zone");
                throw new DuplicateZoneNameException(eventId, normalizedZoneName);
            }

            TicketZoneRecord created = eventRepository.insertZone(
                    eventId,
                    normalizedZoneName,
                    request.price(),
                    request.capacity()
            );
            eventMetrics.incrementZoneCreated();
            log.info("Ticket zone added eventId={} zoneId={} capacity={}", eventId, created.id(), created.capacity());
            return toZoneResponse(created);
        });
    }

    private EventResponse toEventResponse(EventRecord record) {
        return new EventResponse(
                record.id(),
                record.title(),
                record.description(),
                record.venue(),
                record.eventDate(),
                record.status(),
                record.createdBy(),
                record.createdAt()
        );
    }

    private TicketZoneResponse toZoneResponse(TicketZoneRecord record) {
        return new TicketZoneResponse(
                record.id(),
                record.eventId(),
                record.zoneName(),
                record.price(),
                record.capacity(),
                record.remaining(),
                record.version()
        );
    }
}
