-- ตาราง Idempotent Consumer: เก็บ event_id ที่ประมวลผลไปแล้วเพื่อป้องกันการตัดเงินซ้ำจาก Kafka At-Least-Once Delivery
CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    topic VARCHAR(100) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE,
    booking_id UUID NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    zone_id BIGINT NOT NULL,
    qty INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    gateway_reference VARCHAR(100),
    failure_reason VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payments_booking_id ON payments (booking_id);
CREATE INDEX IF NOT EXISTS idx_payments_user_id ON payments (user_id);
