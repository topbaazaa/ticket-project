import type { RequestTraceEntry } from '../../types/health';

type Listener = (entries: RequestTraceEntry[]) => void;

const MAX_ENTRIES = 25;
let entries: RequestTraceEntry[] = [];
const listeners = new Set<Listener>();

function emit(): void {
  const snapshot = [...entries];
  listeners.forEach((listener) => listener(snapshot));
}

export const requestTraceStore = {
  add(entry: RequestTraceEntry): void {
    entries = [entry, ...entries].slice(0, MAX_ENTRIES);
    emit();
  },

  getAll(): RequestTraceEntry[] {
    return [...entries];
  },

  getLatest(): RequestTraceEntry | null {
    return entries[0] ?? null;
  },

  clear(): void {
    entries = [];
    emit();
  },

  subscribe(listener: Listener): () => void {
    listeners.add(listener);
    listener([...entries]);
    return () => {
      listeners.delete(listener);
    };
  },
};
