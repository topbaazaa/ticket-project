import { useCallback, useEffect, useState } from 'react';
import { bookingService } from '../services/bookingService';
import { eventService } from '../services/eventService';
import { paymentService } from '../services/paymentService';
import { notificationService } from '../services/notificationService';
import { normalizeApiError } from '../services/http/errorNormalizer';
import type { BookingItem, BookingStatus } from '../types/booking';
import type { PaymentRecord } from '../types/payment';
import type { NotificationRecord } from '../types/notification';
import type { NormalizedApiError } from '../types/apiError';

export interface ZoneCatalogEntry {
  zoneId: number;
  zoneName: string;
  price: number;
  eventId: number;
  eventTitle: string;
  venue: string;
  eventDate: string;
}

export function useMyBookings(isAuthenticated: boolean, sessionUserId?: string) {
  const [bookings, setBookings] = useState<BookingItem[]>([]);
  const [paymentsByBookingId, setPaymentsByBookingId] = useState<Record<string, PaymentRecord>>({});
  const [notifications, setNotifications] = useState<NotificationRecord[]>([]);
  const [zoneCatalog, setZoneCatalog] = useState<Record<number, ZoneCatalogEntry>>({});
  const [isLoading, setIsLoading] = useState(false);
  const [updatingBookingId, setUpdatingBookingId] = useState<string | null>(null);
  const [error, setError] = useState<NormalizedApiError | null>(null);
  const [reloadTick, setReloadTick] = useState(0);

  const refetch = useCallback(() => {
    setReloadTick((t) => t + 1);
  }, []);

  useEffect(() => {
    if (!isAuthenticated) {
      setBookings([]);
      setPaymentsByBookingId({});
      setNotifications([]);
      setError(null);
      return;
    }

    const controller = new AbortController();
    setIsLoading(true);
    setError(null);

    const loadCatalog = async (): Promise<Record<number, ZoneCatalogEntry>> => {
      try {
        const events = await eventService.listEvents(undefined, controller.signal);
        const details = await Promise.all(
          events.map((ev) => eventService.getEventDetail(ev.id, controller.signal))
        );
        const map: Record<number, ZoneCatalogEntry> = {};
        for (const d of details) {
          for (const z of d.zones) {
            map[z.id] = {
              zoneId: z.id,
              zoneName: z.zoneName,
              price: Number(z.price),
              eventId: d.event.id,
              eventTitle: d.event.title,
              venue: d.event.venue,
              eventDate: d.event.eventDate,
            };
          }
        }
        return map;
      } catch {
        return {};
      }
    };

    // ดึงประวัติจาก booking-service, payment-service, notification-service (อิง JWT กัน IDOR) + ชื่องาน/โซนจาก event-service
    Promise.all([
      bookingService.listMyBookings(controller.signal),
      paymentService.listMyPayments(controller.signal).catch(() => [] as PaymentRecord[]),
      notificationService.listMyNotifications(controller.signal).catch(() => [] as NotificationRecord[]),
      loadCatalog(),
    ])
      .then(([bookingList, paymentList, notifList, catalogMap]) => {
        setBookings(bookingList);
        const paymentMap: Record<string, PaymentRecord> = {};
        for (const p of paymentList) {
          paymentMap[p.bookingId] = p;
        }
        setPaymentsByBookingId(paymentMap);
        setNotifications(notifList);
        setZoneCatalog(catalogMap);
      })
      .catch((err) => {
        const normalized = normalizeApiError(err);
        if (!normalized.isCanceled) {
          setError(normalized);
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [isAuthenticated, sessionUserId, reloadTick]);

  const updateBookingStatus = useCallback(
    async (bookingId: string, status: BookingStatus) => {
      setUpdatingBookingId(bookingId);
      setError(null);
      try {
        const updated = await bookingService.updateBookingStatusOptimistic(bookingId, status);
        setBookings((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      } catch (err) {
        setError(normalizeApiError(err));
      } finally {
        setUpdatingBookingId(null);
      }
    },
    []
  );

  return {
    bookings,
    paymentsByBookingId,
    notifications,
    zoneCatalog,
    isLoading,
    updatingBookingId,
    error,
    refetch,
    updateBookingStatus,
  };
}
