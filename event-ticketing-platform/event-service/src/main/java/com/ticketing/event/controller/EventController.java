package com.ticketing.event.controller;

import com.ticketing.event.config.OpenApiConfig;
import com.ticketing.event.dto.CreateEventRequest;
import com.ticketing.event.dto.EventResponse;
import com.ticketing.event.dto.EventResponse.EventDetailResponse;
import com.ticketing.event.dto.EventResponse.TicketZoneResponse;
import com.ticketing.event.model.EventStatus;
import com.ticketing.event.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Events", description = "จัดการข้อมูลงานอีเวนต์และโซนที่นั่ง (Layered Architecture + JdbcTemplate + RowMapper)")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @Operation(summary = "ค้นหารายการงานอีเวนต์ทั้งหมด", description = "รองรับการกรองตาม status และ keyword ด้วย Parameterized SQL")
    public List<EventResponse> listEvents(
            @Parameter(description = "กรองตามสถานะงานอีเวนต์") @RequestParam(required = false) EventStatus status,
            @Parameter(description = "ค้นหาจากชื่องานหรือสถานที่") @RequestParam(required = false) String keyword) {
        return eventService.listEvents(status, keyword);
    }

    @GetMapping("/{eventId}")
    @Operation(summary = "ดูรายละเอียดงานอีเวนต์พร้อมโซนที่นั่งและจำนวนคงเหลือ")
    public EventDetailResponse getEventDetail(@PathVariable Long eventId) {
        return eventService.getEventDetail(eventId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
    @Operation(summary = "สร้างงานอีเวนต์ใหม่พร้อมโซนที่นั่งเริ่มต้น", description = "ดึง currentUserId จาก JWT Bearer Token อัตโนมัติ")
    public EventDetailResponse createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication) {
        // ป้องกัน IDOR/Mass Assignment: ดึงผู้สร้างจาก SecurityContext แทนการรับจาก Request Body
        String currentUserId = authentication.getName();
        return eventService.createEvent(request, currentUserId);
    }

    @PostMapping("/{eventId}/zones")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
    @Operation(summary = "เพิ่มโซนที่นั่งในงานอีเวนต์", description = "อนุญาตเฉพาะเจ้าของงานอีเวนต์ (ป้องกัน IDOR)")
    public TicketZoneResponse addZone(
            @PathVariable Long eventId,
            @Valid @RequestBody CreateEventRequest.CreateTicketZoneRequest request,
            Authentication authentication) {
        String currentUserId = authentication.getName();
        return eventService.addTicketZone(eventId, request, currentUserId);
    }
}
