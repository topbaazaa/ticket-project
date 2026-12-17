CREATE TABLE IF NOT EXISTS notification_logs (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE,
    booking_id UUID,
    user_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    channel VARCHAR(30) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message_summary VARCHAR(500) NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notification_logs_user_id ON notification_logs (user_id);
CREATE INDEX IF NOT EXISTS idx_notification_logs_booking_id ON notification_logs (booking_id);
