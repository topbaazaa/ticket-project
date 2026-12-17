export interface NotificationRecord {
  id: string;
  eventId: string;
  bookingId: string | null;
  userId: string;
  eventType: 'BOOKING_CREATED' | 'PAYMENT_COMPLETED' | 'PAYMENT_FAILED' | 'MANUAL_TEST' | string;
  channel: string;
  subject: string;
  messageSummary: string;
  sentAt: string;
}

export interface SendTestNotificationRequest {
  channel: string;
  subject: string;
  message: string;
}
