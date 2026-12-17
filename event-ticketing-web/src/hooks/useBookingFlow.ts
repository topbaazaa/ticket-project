import { useCallback, useState } from 'react';
import { bookingService } from '../services/bookingService';
import { normalizeApiError } from '../services/http/errorNormalizer';
import type { BookingItem, BookingStatus, LockingMode } from '../types/booking';
import type { NormalizedApiError } from '../types/apiError';

export interface BookingAttemptLog {
  attempt: number;
  idempotencyKey: string;
  mode: LockingMode;
  bookingIds: string[];
  isDuplicateReplay: boolean;
  timestamp: string;
}

export function useBookingFlow(onSuccessRefresh: () => void) {
  const [mode, setMode] = useState<LockingMode>('ATOMIC');
  // สร้าง Idempotency-Key (UUID) ต่อ 1 รายการสั่งซื้อ เพื่อป้องกันการกดจองซ้ำแล้วตัดโควตาเบิ้ล
  const [idempotencyKey, setIdempotencyKey] = useState<string>(() => crypto.randomUUID());
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<NormalizedApiError | null>(null);
  const [lastBookings, setLastBookings] = useState<BookingItem[]>([]);
  const [attemptLogs, setAttemptLogs] = useState<BookingAttemptLog[]>([]);

  const regenerateIdempotencyKey = useCallback(() => {
    setIdempotencyKey(crypto.randomUUID());
    setLastBookings([]);
    setAttemptLogs([]);
    setError(null);
  }, []);

  const submitBooking = useCallback(
    async (
      selectedZones: Array<{ zoneId: number; qty: number }>,
      options?: { isDuplicateReplay?: boolean }
    ) => {
      if (isSubmitting) return;
      if (selectedZones.length === 0) {
        setError({
          status: 400,
          title: 'ยังไม่ได้เลือกโซนที่นั่ง',
          message: 'กรุณาเลือกโซนที่นั่งอย่างน้อย 1 โซนก่อนยืนยันการจอง',
        });
        return;
      }

      // ปิดปุ่มระหว่างรอ Response เพื่อป้องกัน Double Submit
      setIsSubmitting(true);
      setError(null);

      try {
        let result: BookingItem[];
        if (mode === 'PESSIMISTIC') {
          result = await bookingService.createPessimisticBooking(
            { items: selectedZones },
            idempotencyKey
          );
        } else {
          // ทั้งโหมด ATOMIC และ OPTIMISTIC_DEMO เริ่มสร้างการจองผ่าน Atomic SQL พร้อม Idempotency-Key
          const primary = selectedZones[0];
          const single = await bookingService.createAtomicBooking(
            { zoneId: primary.zoneId, qty: primary.qty },
            idempotencyKey
          );
          result = [single];
        }

        setLastBookings(result);
        setAttemptLogs((prev) => [
          {
            attempt: prev.length + 1,
            idempotencyKey,
            mode,
            bookingIds: result.map((b) => b.id),
            isDuplicateReplay: Boolean(options?.isDuplicateReplay),
            timestamp: new Date().toLocaleTimeString('th-TH'),
          },
          ...prev,
        ]);

        // รีเฟรชจำนวนที่นั่งคงเหลือจาก event-service ทันที
        onSuccessRefresh();
      } catch (err) {
        setError(normalizeApiError(err));
      } finally {
        setIsSubmitting(false);
      }
    },
    [idempotencyKey, isSubmitting, mode, onSuccessRefresh]
  );

  const runOptimisticStatusUpdate = useCallback(
    async (bookingId: string, targetStatus: BookingStatus) => {
      if (isSubmitting) return;
      setIsSubmitting(true);
      setError(null);
      try {
        const updated = await bookingService.updateBookingStatusOptimistic(bookingId, targetStatus);
        setLastBookings((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
        onSuccessRefresh();
      } catch (err) {
        setError(normalizeApiError(err));
      } finally {
        setIsSubmitting(false);
      }
    },
    [isSubmitting, onSuccessRefresh]
  );

  return {
    mode,
    setMode,
    idempotencyKey,
    regenerateIdempotencyKey,
    isSubmitting,
    error,
    lastBookings,
    attemptLogs,
    submitBooking,
    runOptimisticStatusUpdate,
  };
}
