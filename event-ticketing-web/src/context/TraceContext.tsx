import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { requestTraceStore } from '../services/http/requestTraceStore';
import type { RequestTraceEntry } from '../types/health';

interface TraceContextValue {
  traces: RequestTraceEntry[];
  latestTrace: RequestTraceEntry | null;
  clearTraces: () => void;
}

const TraceContext = createContext<TraceContextValue | null>(null);

export function TraceProvider({ children }: { children: ReactNode }) {
  const [traces, setTraces] = useState<RequestTraceEntry[]>(() => requestTraceStore.getAll());

  useEffect(() => {
    return requestTraceStore.subscribe(setTraces);
  }, []);

  return (
    <TraceContext
      value={{
        traces,
        latestTrace: traces[0] ?? null,
        clearTraces: () => requestTraceStore.clear(),
      }}
    >
      {children}
    </TraceContext>
  );
}

export function useTrace(): TraceContextValue {
  const ctx = useContext(TraceContext);
  if (!ctx) {
    throw new Error('useTrace must be used inside <TraceProvider>');
  }
  return ctx;
}
