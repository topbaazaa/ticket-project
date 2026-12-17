import { useCallback, useEffect, useState } from 'react';
import { eventService } from '../services/eventService';
import { normalizeApiError } from '../services/http/errorNormalizer';
import type { EventDetail } from '../types/event';
import type { NormalizedApiError } from '../types/apiError';

export function useEventDetail(eventId: number) {
  const [detail, setDetail] = useState<EventDetail | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<NormalizedApiError | null>(null);
  const [reloadTick, setReloadTick] = useState(0);

  const refetch = useCallback(() => {
    setReloadTick((t) => t + 1);
  }, []);

  useEffect(() => {
    if (!Number.isFinite(eventId) || eventId <= 0) {
      setError({ status: 400, title: 'Event ID ไม่ถูกต้อง', message: 'กรุณาเลือกงานอีเวนต์จากหน้ารายการ' });
      setIsLoading(false);
      return;
    }

    const controller = new AbortController();
    setIsLoading(true);
    setError(null);

    eventService
      .getEventDetail(eventId, controller.signal)
      .then((data) => {
        setDetail(data);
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
  }, [eventId, reloadTick]);

  return { detail, isLoading, error, refetch };
}
