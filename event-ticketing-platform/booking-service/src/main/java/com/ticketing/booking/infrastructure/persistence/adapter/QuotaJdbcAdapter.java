package com.ticketing.booking.infrastructure.persistence.adapter;

import com.ticketing.booking.application.port.out.QuotaPort;
import com.ticketing.booking.domain.exception.InsufficientQuotaException;
import com.ticketing.booking.domain.exception.ZoneNotFoundException;
import com.ticketing.booking.domain.model.ZoneOrderLine;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Component
public class QuotaJdbcAdapter implements QuotaPort {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public QuotaJdbcAdapter(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean deductAtomic(Long zoneId, int qty) {
        // Atomic SQL: ตัดสต็อกในคำสั่ง UPDATE เดียว พร้อมเงื่อนไข remaining >= :qty ป้องกัน Overselling และ SQL Injection
        String sql = """
                UPDATE ticket_zones
                SET remaining = remaining - :qty,
                    version = version + 1,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :zoneId
                  AND remaining >= :qty
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("zoneId", zoneId)
                .addValue("qty", qty);

        int updatedRows = jdbcTemplate.update(sql, params);
        if (updatedRows > 0) {
            return true;
        }

        // ตรวจสอบว่า zoneId มีอยู่จริงหรือไม่ เพื่อแยก Error ระหว่าง ZoneNotFound กับ InsufficientQuota
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM ticket_zones WHERE id = :zoneId",
                new MapSqlParameterSource("zoneId", zoneId),
                Integer.class
        );
        if (exists == null || exists == 0) {
            throw new ZoneNotFoundException(zoneId);
        }
        return false;
    }

    @Override
    public void deductWithPessimisticLockOrdered(List<ZoneOrderLine> orderLines) {
        // ป้องกัน Deadlock: รวมจำนวนตาม zoneId และเรียงลำดับ ID จากน้อยไปมากด้วย TreeMap ก่อนล็อกแถว (SELECT ... FOR UPDATE)
        Map<Long, Integer> sortedQtyByZoneId = new TreeMap<>();
        for (ZoneOrderLine line : orderLines) {
            sortedQtyByZoneId.merge(line.zoneId(), line.qty(), Integer::sum);
        }
        List<Long> orderedZoneIds = List.copyOf(sortedQtyByZoneId.keySet());

        String lockSql = """
                SELECT id, remaining
                FROM ticket_zones
                WHERE id IN (:zoneIds)
                ORDER BY id ASC
                FOR UPDATE
                """;

        Map<Long, Integer> lockedRemainingByZone = new LinkedHashMap<>();
        jdbcTemplate.query(
                lockSql,
                new MapSqlParameterSource("zoneIds", orderedZoneIds),
                rs -> {
                    lockedRemainingByZone.put(rs.getLong("id"), rs.getInt("remaining"));
                }
        );

        // ตรวจสอบว่าทุกโซนมีอยู่จริงและมีโควตาพอ ก่อนทำการอัปเดตทั้งหมดใน Transaction เดียว
        for (Map.Entry<Long, Integer> entry : sortedQtyByZoneId.entrySet()) {
            Long zoneId = entry.getKey();
            int requestedQty = entry.getValue();
            Integer remaining = lockedRemainingByZone.get(zoneId);
            if (remaining == null) {
                throw new ZoneNotFoundException(zoneId);
            }
            if (remaining < requestedQty) {
                throw new InsufficientQuotaException(zoneId, requestedQty);
            }
        }

        String updateSql = """
                UPDATE ticket_zones
                SET remaining = remaining - :qty,
                    version = version + 1,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :zoneId
                """;
        for (Map.Entry<Long, Integer> entry : sortedQtyByZoneId.entrySet()) {
            jdbcTemplate.update(
                    updateSql,
                    new MapSqlParameterSource()
                            .addValue("zoneId", entry.getKey())
                            .addValue("qty", entry.getValue())
            );
        }
    }

    @Override
    public void restoreQuota(Long zoneId, int qty) {
        String sql = """
                UPDATE ticket_zones
                SET remaining = LEAST(capacity, remaining + :qty),
                    version = version + 1,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :zoneId
                """;
        jdbcTemplate.update(
                sql,
                new MapSqlParameterSource()
                        .addValue("zoneId", zoneId)
                        .addValue("qty", qty)
        );
    }
}
