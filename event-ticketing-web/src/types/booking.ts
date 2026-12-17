export type BookingStatus = 'PENDING_PAYMENT' | 'CONFIRMED' | 'CANCELLED';

export type LockingMode = 'ATOMIC' | 'PESSIMISTIC' | 'OPTIMISTIC_DEMO';

export interface BookingItem {
  id: string;
  userId: string;
  zoneId: number;
  qty: number;
  status: BookingStatus;
  lockingStrategy: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateAtomicBookingRequest {
  zoneId: number;
  qty: number;
}

export interface PessimisticZoneItem {
  zoneId: number;
  qty: number;
}

export interface CreatePessimisticBookingRequest {
  items: PessimisticZoneItem[];
}

export interface UpdateBookingStatusRequest {
  status: BookingStatus;
}
