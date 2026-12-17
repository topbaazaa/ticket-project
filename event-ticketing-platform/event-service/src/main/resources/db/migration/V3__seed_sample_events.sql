-- ข้อมูลตัวอย่างสำหรับทดลองยิง API ผ่าน Swagger UI ได้ทันที
INSERT INTO events (id, title, description, venue, event_date, status, created_by)
VALUES
    (1, 'Bangkok Rock Festival 2026', 'Annual live rock concert featuring top regional bands.', 'Rajamangala National Stadium', '2026-12-30T19:00:00+07:00', 'PUBLISHED', 'organizer-1'),
    (2, 'Java & Cloud Native Summit 2026', 'Hands-on microservices, Kafka, and Java 21/25 deep-dive conference.', 'Queen Sirikit National Convention Center', '2027-01-20T09:00:00+07:00', 'PUBLISHED', 'organizer-1')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ticket_zones (id, event_id, zone_name, price, capacity, remaining, version)
VALUES
    (1, 1, 'VIP Front Row', 5500.00, 100, 100, 0),
    (2, 1, 'Regular Standing', 2500.00, 500, 500, 0),
    (3, 2, 'Workshop Pass', 3900.00, 80, 80, 0),
    (4, 2, 'General Admission', 1500.00, 300, 300, 0)
ON CONFLICT (id) DO NOTHING;

-- Sync sequence ให้ค่าถัดไปไม่ชนกับข้อมูล Seed
SELECT setval(pg_get_serial_sequence('events', 'id'), COALESCE((SELECT MAX(id) FROM events), 1), true);
SELECT setval(pg_get_serial_sequence('ticket_zones', 'id'), COALESCE((SELECT MAX(id) FROM ticket_zones), 1), true);
