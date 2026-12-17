import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios';
import { tokenStore } from './tokenStore';
import { requestTraceStore } from './requestTraceStore';

interface TimedRequestConfig extends InternalAxiosRequestConfig {
  _startedAt?: number;
  _requestId?: string;
}

/**
 * สร้าง Axios Instance แยกตามแต่ละ Microservice พร้อม Interceptors กลาง:
 * 1) แนบ X-Request-Id (UUID) ทุกคำขอเพื่อไล่ Trace ตรงกับ MDC ใน Log ของ Spring Boot
 * 2) แนบ Authorization: Bearer <token> จาก tokenStore อัตโนมัติ (ไม่ Hardcode Token)
 */
export function createServiceHttpClient(serviceName: string, baseURL: string): AxiosInstance {
  const client = axios.create({
    baseURL,
    timeout: 10000,
    headers: {
      'Content-Type': 'application/json',
    },
  });

  client.interceptors.request.use((config: TimedRequestConfig) => {
    // แนบ X-Request-Id อัตโนมัติทุก Request เพื่อเชื่อมกับ RequestIdMdcFilter ของฝั่ง Spring Boot
    const existingReqId = config.headers.get('X-Request-Id');
    const requestId =
      typeof existingReqId === 'string' && existingReqId.trim().length > 0
        ? existingReqId.trim()
        : crypto.randomUUID();

    config.headers.set('X-Request-Id', requestId);
    config._requestId = requestId;
    config._startedAt = performance.now();

    // แนบ JWT Bearer Token อัตโนมัติเมื่อผู้ใช้เข้าสู่ระบบแล้ว
    const accessToken = tokenStore.getAccessToken();
    if (accessToken && !config.headers.get('Authorization')) {
      config.headers.set('Authorization', `Bearer ${accessToken}`);
    }

    return config;
  });

  client.interceptors.response.use(
    (response) => {
      const cfg = response.config as TimedRequestConfig;
      const durationMs = cfg._startedAt ? Math.round(performance.now() - cfg._startedAt) : 0;
      const traceId =
        (response.headers['x-request-id'] as string | undefined) || cfg._requestId || 'unknown';
      const idemHeader = cfg.headers.get('Idempotency-Key');

      requestTraceStore.add({
        requestId: traceId,
        service: serviceName,
        method: (cfg.method || 'GET').toUpperCase(),
        url: cfg.url || '/',
        status: response.status,
        durationMs,
        idempotencyKey: typeof idemHeader === 'string' ? idemHeader : undefined,
        timestamp: new Date().toISOString(),
      });

      return response;
    },
    (error) => {
      if (!axios.isCancel(error) && axios.isAxiosError(error)) {
        const cfg = error.config as TimedRequestConfig | undefined;
        const durationMs = cfg?._startedAt ? Math.round(performance.now() - cfg._startedAt) : 0;
        const traceId =
          (error.response?.headers?.['x-request-id'] as string | undefined) ||
          cfg?._requestId ||
          'unknown';
        const idemHeader = cfg?.headers?.get('Idempotency-Key');

        requestTraceStore.add({
          requestId: traceId,
          service: serviceName,
          method: (cfg?.method || 'GET').toUpperCase(),
          url: cfg?.url || '/',
          status: error.response?.status ?? 'ERROR',
          durationMs,
          idempotencyKey: typeof idemHeader === 'string' ? idemHeader : undefined,
          timestamp: new Date().toISOString(),
        });
      }
      return Promise.reject(error);
    }
  );

  return client;
}
