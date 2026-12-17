export const env = {
  eventApiUrl: import.meta.env.VITE_EVENT_API_URL || 'http://localhost:8081',
  bookingApiUrl: import.meta.env.VITE_BOOKING_API_URL || 'http://localhost:8082',
  paymentApiUrl: import.meta.env.VITE_PAYMENT_API_URL || 'http://localhost:8083',
  notificationApiUrl: import.meta.env.VITE_NOTIFICATION_API_URL || 'http://localhost:8084',
} as const;
