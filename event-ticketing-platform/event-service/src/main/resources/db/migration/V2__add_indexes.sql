-- สร้าง Index บนคอลัมน์ที่ถูกใช้กรองและเรียงลำดับบ่อย เพื่อเพิ่มประสิทธิภาพการ Query
CREATE INDEX IF NOT EXISTS idx_events_status ON events (status);
CREATE INDEX IF NOT EXISTS idx_events_event_date ON events (event_date);
CREATE INDEX IF NOT EXISTS idx_events_status_event_date ON events (status, event_date);
CREATE INDEX IF NOT EXISTS idx_ticket_zones_event_id ON ticket_zones (event_id);
