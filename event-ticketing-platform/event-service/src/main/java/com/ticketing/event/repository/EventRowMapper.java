package com.ticketing.event.repository;

import com.ticketing.event.model.EventRecord;
import com.ticketing.event.model.EventStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

@Component
public class EventRowMapper implements RowMapper<EventRecord> {

    @Override
    public EventRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new EventRecord(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("venue"),
                rs.getObject("event_date", OffsetDateTime.class),
                EventStatus.valueOf(rs.getString("status")),
                rs.getString("created_by"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
