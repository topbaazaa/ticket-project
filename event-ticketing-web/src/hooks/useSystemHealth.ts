import { useCallback, useEffect, useState } from 'react';
import { healthService } from '../services/healthService';
import type { ServiceHealthSnapshot } from '../types/health';

export function useSystemHealth() {
  const [services, setServices] = useState<ServiceHealthSnapshot[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [reloadTick, setReloadTick] = useState(0);

  const refetch = useCallback(() => {
    setReloadTick((t) => t + 1);
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);

    healthService
      .checkAll(controller.signal)
      .then((snapshots) => {
        if (!controller.signal.aborted) {
          setServices(snapshots);
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [reloadTick]);

  return { services, isLoading, refetch };
}
