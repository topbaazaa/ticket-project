import { env } from '../config/env';
import { createServiceHttpClient } from './http/httpClient';
import type { NotificationRecord, SendTestNotificationRequest } from '../types/notification';
import type { ActuatorHealthResponse } from '../types/health';

const notificationClient = createServiceHttpClient('notification-service', env.notificationApiUrl);

export const notificationService = {
  async listMyNotifications(signal?: AbortSignal): Promise<NotificationRecord[]> {
    const { data } = await notificationClient.get<NotificationRecord[]>('/api/v1/notifications/me', {
      signal,
    });
    return data;
  },

  async sendTestNotification(payload: SendTestNotificationRequest): Promise<NotificationRecord> {
    const { data } = await notificationClient.post<NotificationRecord>(
      '/api/v1/notifications/test',
      payload
    );
    return data;
  },

  async checkHealth(signal?: AbortSignal): Promise<{ data: ActuatorHealthResponse; requestId: string | null }> {
    const response = await notificationClient.get<ActuatorHealthResponse>('/actuator/health', {
      signal,
    });
    return {
      data: response.data,
      requestId: (response.headers['x-request-id'] as string | undefined) ?? null,
    };
  },
};
