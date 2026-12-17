export interface PaymentRecord {
  id: string;
  eventId: string;
  bookingId: string;
  userId: string;
  zoneId: number;
  qty: number;
  status: 'COMPLETED' | 'FAILED' | string;
  gatewayReference: string | null;
  failureReason: string | null;
  createdAt: string;
}
