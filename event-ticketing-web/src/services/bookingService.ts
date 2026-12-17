import { env } from '../config/env';
import { createServiceHttpClient } from './http/httpClient';
import type {
  BookingItem,
  BookingStatus,
  CreateAtomicBookingRequest,
  CreatePessimisticBookingRequest,
} from '../types/booking';
import type { ActuatorHealthResponse } from '../types/health';

const bookingClient = createServiceHttpClient('booking-service', env.bookingApiUrl);

export const bookingService = {
  /**
   * จองตั๋วด้วย Atomic SQL พร้อมแนบ Header Idempotency-Key (UUID) เพื่อป้องกันการตัดโควตาซ้ำ
   */
  async createAtomicBooking(
    payload: CreateAtomicBookingRequest,
    idempotencyKey: string
  ): Promise<BookingItem> {
    const { data } = await bookingClient.post<BookingItem>('/api/v1/bookings/atomic', payload, {
      headers: {
        'Idempotency-Key': idempotencyKey,
      },
    });
    return data;
  },

  /**
   * จองตั๋ว 1 หรือหลายโซนพร้อมกันด้วย Pessimistic Locking (SELECT ... FOR UPDATE เรียง ID กัน Deadlock)
   */
  async createPessimisticBooking(
    payload: CreatePessimisticBookingRequest,
    idempotencyKey: string
  ): Promise<BookingItem[]> {
    const { data } = await bookingClient.post<BookingItem[]>(
      '/api/v1/bookings/pessimistic',
      payload,
      {
        headers: {
          'Idempotency-Key': idempotencyKey,
        },
      }
    );
    return data;
  },

  /**
   * อัปเดตสถานะการจองด้วย Optimistic Locking (@Version + @Retryable นอก @Transactional)
   */
  async updateBookingStatusOptimistic(
    bookingId: string,
    status: BookingStatus
  ): Promise<BookingItem> {
    const { data } = await bookingClient.patch<BookingItem>(`/api/v1/bookings/${bookingId}/status`, {
      status,
    });
    return data;
  },

  /**
   * ดึงประวัติการจองของผู้ใช้ปัจจุบันโดยอิงจาก JWT Token เท่านั้น (ไม่ส่ง userId จาก Frontend เพื่อกัน IDOR)
   */
  async listMyBookings(signal?: AbortSignal): Promise<BookingItem[]> {
    const { data } = await bookingClient.get<BookingItem[]>('/api/v1/bookings/me', { signal });
    return data;
  },

  /**
   * ดูรายละเอียด Booking ตาม ID (ใช้ทดสอบ Anti-IDOR เมื่อสลับไปใช้ Token ของ User อื่น)
   */
  async getBookingById(bookingId: string, signal?: AbortSignal): Promise<BookingItem> {
    const { data } = await bookingClient.get<BookingItem>(`/api/v1/bookings/${bookingId}`, {
      signal,
    });
    return data;
  },

  async checkHealth(signal?: AbortSignal): Promise<{ data: ActuatorHealthResponse; requestId: string | null }> {
    const response = await bookingClient.get<ActuatorHealthResponse>('/actuator/health', { signal });
    return {
      data: response.data,
      requestId: (response.headers['x-request-id'] as string | undefined) ?? null,
    };
  },
};
