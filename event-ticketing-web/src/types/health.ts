export interface ActuatorHealthResponse {
  status: 'UP' | 'DOWN' | 'OUT_OF_SERVICE' | 'UNKNOWN' | string;
  components?: Record<string, { status: string }>;
}

export interface ServiceHealthSnapshot {
  serviceKey: 'event' | 'booking' | 'payment' | 'notification';
  name: string;
  port: number;
  baseUrl: string;
  swaggerUrl: string;
  architecture: string;
  status: 'UP' | 'DOWN';
  latencyMs: number;
  requestId: string | null;
  checkedAt: string;
  errorMessage?: string;
}

export interface RequestTraceEntry {
  requestId: string;
  service: string;
  method: string;
  url: string;
  status: number | 'ERROR';
  durationMs: number;
  idempotencyKey?: string;
  timestamp: string;
}
