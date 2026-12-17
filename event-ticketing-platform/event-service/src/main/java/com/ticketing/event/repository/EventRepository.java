package com.ticketing.event.repository;

import com.ticketing.event.model.EventRecord;
import com.ticketing.event.model.EventStatus;
import com.ticketing.event.model.TicketZoneRecord;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class EventRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final EventRowMapper eventRowMapper;
    private final TicketZoneRowMapper ticketZoneRowMapper;

    public EventRepository(NamedParameterJdbcTemplate jdbcTemplate,
                           EventRowMapper eventRowMapper,
                           TicketZoneRowMapper ticketZoneRowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventRowMapper = eventRowMapper;
        this.ticketZoneRowMapper = ticketZoneRowMapper;
    }

    public List<EventRecord> findAll(EventStatus status, String keyword) {
        // ป้องกัน SQL Injection: ใช้ Parameterized Query (:status, :keyword) เสมอ ห้ามต่อ String SQL จาก Input ผู้ใช้
        // ระบุ CAST(... AS VARCHAR) และ Types.VARCHAR เพื่อให้ PostgreSQL รู้ชนิดข้อมูลแม้พารามิเตอร์จะเป็น null
        String sql = """
                SELECT id, title, description, venue, event_date, status, created_by, created_at, updated_at
                FROM events
                WHERE (CAST(:status AS VARCHAR) IS NULL OR status = :status)
                  AND (CAST(:keyword AS VARCHAR) IS NULL OR LOWER(title) LIKE LOWER(:keyword) OR LOWER(venue) LIKE LOWER(:keyword))
                ORDER BY event_date ASC, id ASC
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("status", status != null ? status.name() : null, Types.VARCHAR)
                .addValue("keyword", (keyword != null && !keyword.isBlank()) ? "%" + keyword.trim() + "%" : null, Types.VARCHAR);

        return jdbcTemplate.query(sql, params, eventRowMapper);
    }

    public Optional<EventRecord> findById(Long eventId) {
        // ใช้ Parameterized Query (:id) เพื่อป้องกัน SQL Injection
        String sql = """
                SELECT id, title, description, venue, event_date, status, created_by, created_at, updated_at
                FROM events
                WHERE id = :id
                """;
        List<EventRecord> results = jdbcTemplate.query(sql, new MapSqlParameterSource("id", eventId), eventRowMapper);
        return results.stream().findFirst();
    }

    public List<TicketZoneRecord> findZonesByEventId(Long eventId) {
        String sql = """
                SELECT id, event_id, zone_name, price, capacity, remaining, version, created_at, updated_at
                FROM ticket_zones
                WHERE event_id = :eventId
                ORDER BY id ASC
                """;
        return jdbcTemplate.query(sql, new MapSqlParameterSource("eventId", eventId), ticketZoneRowMapper);
    }

    public EventRecord insertEvent(String title, String description, String venue,
                                   OffsetDateTime eventDate, EventStatus status, String createdBy) {
        String sql = """
                INSERT INTO events (title, description, venue, event_date, status, created_by)
                VALUES (:title, :description, :venue, :eventDate, :status, :createdBy)
                RETURNING id, title, description, venue, event_date, status, created_by, created_at, updated_at
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("title", title, Types.VARCHAR)
                .addValue("description", description, Types.VARCHAR)
                .addValue("venue", venue, Types.VARCHAR)
                .addValue("eventDate", eventDate)
                .addValue("status", status.name(), Types.VARCHAR)
                .addValue("createdBy", createdBy, Types.VARCHAR);

        return jdbcTemplate.queryForObject(sql, params, eventRowMapper);
    }

    public TicketZoneRecord insertZone(Long eventId, String zoneName, BigDecimal price, int capacity) {
        String sql = """
                INSERT INTO ticket_zones (event_id, zone_name, price, capacity, remaining, version)
                VALUES (:eventId, :zoneName, :price, :capacity, :remaining, 0)
                RETURNING id, event_id, zone_name, price, capacity, remaining, version, created_at, updated_at
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("eventId", eventId)
                .addValue("zoneName", zoneName)
                .addValue("price", price)
                .addValue("capacity", capacity)
                .addValue("remaining", capacity);

        return jdbcTemplate.queryForObject(sql, params, ticketZoneRowMapper);
    }

    public boolean existsZoneName(Long eventId, String zoneName) {
        String sql = """
                SELECT COUNT(1)
                FROM ticket_zones
                WHERE event_id = :eventId AND LOWER(zone_name) = LOWER(:zoneName)
                """;
        Integer count = jdbcTemplate.queryForObject(
                sql,
                new MapSqlParameterSource()
                        .addValue("eventId", eventId)
                        .addValue("zoneName", zoneName),
                Integer.class
        );
        return count != null && count > 0;
    }
}
