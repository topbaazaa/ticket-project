import { useCallback, useEffect, useState } from 'react';
import { eventService } from '../services/eventService';
import { normalizeApiError } from '../services/http/errorNormalizer';
import type { CreateEventRequest, EventItem, EventStatus } from '../types/event';
import type { NormalizedApiError } from '../types/apiError';

export function useEvents() {
  const [events, setEvents] = useState<EventItem[]>([]);
  const [statusFilter, setStatusFilter] = useState<EventStatus | ''>('');
  const [keyword, setKeyword] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<NormalizedApiError | null>(null);
  const [reloadTick, setReloadTick] = useState(0);

  const refetch = useCallback(() => {
    setReloadTick((t) => t + 1);
  }, []);

  useEffect(() => {
    // ป้องกัน Race Condition ด้วย AbortController เมื่อผู้ใช้เปลี่ยนคำค้นหาหรือเปลี่ยนหน้า
    const controller = new AbortController();
    setIsLoading(true);
    setError(null);

    eventService
      .listEvents({ status: statusFilter, keyword }, controller.signal)
      .then((data) => {
        setEvents(data);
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
  }, [statusFilter, keyword, reloadTick]);

  const createEvent = useCallback(
    async (payload: CreateEventRequest) => {
      const created = await eventService.createEvent(payload);
      refetch();
      return created;
    },
    [refetch]
  );

  return {
    events,
    statusFilter,
    setStatusFilter,
    keyword,
    setKeyword,
    isLoading,
    error,
    refetch,
    createEvent,
  };
}
