import { env } from '../config/env';
import { eventService } from './eventService';
import { bookingService } from './bookingService';
import { paymentService } from './paymentService';
import { notificationService } from './notificationService';
import type { ServiceHealthSnapshot } from '../types/health';

const SERVICE_TARGETS = [
  {
    serviceKey: 'event' as const,
    name: 'event-service',
    port: 8081,
    baseUrl: env.eventApiUrl,
    swaggerUrl: `${env.eventApiUrl}/swagger-ui.html`,
    architecture: 'Layered + JdbcTemplate + RowMapper + Flyway',
    checker: (signal?: AbortSignal) => eventService.checkHealth(signal),
  },
  {
    serviceKey: 'booking' as const,
    name: 'booking-service',
    port: 8082,
    baseUrl: env.bookingApiUrl,
    swaggerUrl: `${env.bookingApiUrl}/swagger-ui.html`,
    architecture: 'Hexagonal + Locking + Idempotency + Kafka AFTER_COMMIT',
    checker: (signal?: AbortSignal) => bookingService.checkHealth(signal),
  },
  {
    serviceKey: 'payment' as const,
    name: 'payment-service',
    port: 8083,
    baseUrl: env.paymentApiUrl,
    swaggerUrl: `${env.paymentApiUrl}/swagger-ui.html`,
    architecture: 'Kafka Consumer (payment-group) + Idempotent + Retry/DLT',
    checker: (signal?: AbortSignal) => paymentService.checkHealth(signal),
  },
  {
    serviceKey: 'notification' as const,
    name: 'notification-service',
    port: 8084,
    baseUrl: env.notificationApiUrl,
    swaggerUrl: `${env.notificationApiUrl}/swagger-ui.html`,
    architecture: 'Kafka Fan-out Consumer (notification-group)',
    checker: (signal?: AbortSignal) => notificationService.checkHealth(signal),
  },
];

export const healthService = {
  async checkAll(signal?: AbortSignal): Promise<ServiceHealthSnapshot[]> {
    return Promise.all(
      SERVICE_TARGETS.map(async (target) => {
        const started = performance.now();
        try {
          const res = await target.checker(signal);
          const latencyMs = Math.round(performance.now() - started);
          return {
            serviceKey: target.serviceKey,
            name: target.name,
            port: target.port,
            baseUrl: target.baseUrl,
            swaggerUrl: target.swaggerUrl,
            architecture: target.architecture,
            status: res.data.status === 'UP' ? 'UP' : 'DOWN',
            latencyMs,
            requestId: res.requestId,
            checkedAt: new Date().toISOString(),
          } satisfies ServiceHealthSnapshot;
        } catch (err) {
          const latencyMs = Math.round(performance.now() - started);
          return {
            serviceKey: target.serviceKey,
            name: target.name,
            port: target.port,
            baseUrl: target.baseUrl,
            swaggerUrl: target.swaggerUrl,
            architecture: target.architecture,
            status: 'DOWN',
            latencyMs,
            requestId: null,
            checkedAt: new Date().toISOString(),
            errorMessage: err instanceof Error ? err.message : 'Service unreachable',
          } satisfies ServiceHealthSnapshot;
        }
      })
    );
  },
};
