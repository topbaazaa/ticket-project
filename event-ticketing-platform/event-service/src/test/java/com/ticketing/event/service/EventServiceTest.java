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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    private EventMetrics eventMetrics;
    private EventService eventService;

    @BeforeEach
    void setUp() {
        eventMetrics = new EventMetrics(new SimpleMeterRegistry());
        eventService = new EventService(eventRepository, eventMetrics);
    }

    @Test
    @DisplayName("Happy path: creates event with initial ticket zones")
    void createEvent_happyPath() {
        OffsetDateTime eventDate = OffsetDateTime.now().plusDays(15);
        CreateEventRequest request = new CreateEventRequest(
                "Rock Night 2027",
                "Live concert",
                "Impact Arena",
                eventDate,
                List.of(new CreateEventRequest.CreateTicketZoneRequest("VIP", new BigDecimal("4500.00"), 50))
        );

        EventRecord savedEvent = new EventRecord(
                10L, "Rock Night 2027", "Live concert", "Impact Arena",
                eventDate, EventStatus.PUBLISHED, "organizer-1", OffsetDateTime.now(), OffsetDateTime.now()
        );
        TicketZoneRecord savedZone = new TicketZoneRecord(
                100L, 10L, "VIP", new BigDecimal("4500.00"), 50, 50, 0L, OffsetDateTime.now(), OffsetDateTime.now()
        );

        when(eventRepository.insertEvent(eq("Rock Night 2027"), eq("Live concert"), eq("Impact Arena"),
                eq(eventDate), eq(EventStatus.PUBLISHED), eq("organizer-1"))).thenReturn(savedEvent);
        when(eventRepository.insertZone(10L, "VIP", new BigDecimal("4500.00"), 50)).thenReturn(savedZone);

        EventDetailResponse response = eventService.createEvent(request, "organizer-1");

        assertThat(response.event().id()).isEqualTo(10L);
        assertThat(response.event().createdBy()).isEqualTo("organizer-1");
        assertThat(response.zones()).hasSize(1);
        assertThat(response.zones().get(0).remaining()).isEqualTo(50);
    }

    @Test
    @DisplayName("Edge case: listEvents returns empty list when no events match")
    void listEvents_emptyResult() {
        when(eventRepository.findAll(EventStatus.CANCELLED, "nonexistent")).thenReturn(List.of());

        List<EventResponse> result = eventService.listEvents(EventStatus.CANCELLED, "nonexistent");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Error case: getEventDetail throws EventNotFoundException when event does not exist")
    void getEventDetail_notFound() {
        when(eventRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventService.getEventDetail(999L))
                .isInstanceOf(EventNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("Unauthorized/IDOR case: non-owner cannot add ticket zone to another organizer's event")
    void addTicketZone_unauthorizedUserRejected() {
        EventRecord existingEvent = new EventRecord(
                1L, "Rock Fest", "Desc", "Stadium",
                OffsetDateTime.now().plusDays(10), EventStatus.PUBLISHED, "organizer-1",
                OffsetDateTime.now(), OffsetDateTime.now()
        );
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));

        var zoneRequest = new CreateEventRequest.CreateTicketZoneRequest("Balcony", new BigDecimal("1200.00"), 100);

        assertThatThrownBy(() -> eventService.addTicketZone(1L, zoneRequest, "attacker-user"))
                .isInstanceOf(UnauthorizedEventAccessException.class);

        verify(eventRepository, never()).insertZone(any(), any(), any(), eq(100));
    }

    @Test
    @DisplayName("Error case: adding duplicate zone name throws DuplicateZoneNameException")
    void addTicketZone_duplicateZoneName() {
        EventRecord existingEvent = new EventRecord(
                1L, "Rock Fest", "Desc", "Stadium",
                OffsetDateTime.now().plusDays(10), EventStatus.PUBLISHED, "organizer-1",
                OffsetDateTime.now(), OffsetDateTime.now()
        );
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));
        when(eventRepository.existsZoneName(1L, "VIP")).thenReturn(true);

        var zoneRequest = new CreateEventRequest.CreateTicketZoneRequest("VIP", new BigDecimal("5000.00"), 50);

        assertThatThrownBy(() -> eventService.addTicketZone(1L, zoneRequest, "organizer-1"))
                .isInstanceOf(DuplicateZoneNameException.class);

        verify(eventRepository, never()).insertZone(any(), any(), any(), eq(50));
    }

    @Test
    @DisplayName("Happy path: owner can add new ticket zone")
    void addTicketZone_ownerSuccess() {
        EventRecord existingEvent = new EventRecord(
                1L, "Rock Fest", "Desc", "Stadium",
                OffsetDateTime.now().plusDays(10), EventStatus.PUBLISHED, "organizer-1",
                OffsetDateTime.now(), OffsetDateTime.now()
        );
        TicketZoneRecord inserted = new TicketZoneRecord(
                5L, 1L, "Balcony", new BigDecimal("1200.00"), 100, 100, 0L,
                OffsetDateTime.now(), OffsetDateTime.now()
        );

        when(eventRepository.findById(1L)).thenReturn(Optional.of(existingEvent));
        when(eventRepository.existsZoneName(1L, "Balcony")).thenReturn(false);
        when(eventRepository.insertZone(1L, "Balcony", new BigDecimal("1200.00"), 100)).thenReturn(inserted);

        TicketZoneResponse response = eventService.addTicketZone(
                1L,
                new CreateEventRequest.CreateTicketZoneRequest("Balcony", new BigDecimal("1200.00"), 100),
                "organizer-1"
        );

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.zoneName()).isEqualTo("Balcony");
    }
}
