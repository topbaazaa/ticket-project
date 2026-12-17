package com.ticketing.event.repository;

import com.ticketing.event.model.TicketZoneRecord;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

@Component
public class TicketZoneRowMapper implements RowMapper<TicketZoneRecord> {

    @Override
    public TicketZoneRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new TicketZoneRecord(
                rs.getLong("id"),
                rs.getLong("event_id"),
                rs.getString("zone_name"),
                rs.getBigDecimal("price"),
                rs.getInt("capacity"),
                rs.getInt("remaining"),
                rs.getLong("version"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
