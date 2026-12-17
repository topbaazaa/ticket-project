import { env } from '../config/env';
import { createServiceHttpClient } from './http/httpClient';
import type { PaymentRecord } from '../types/payment';
import type { ActuatorHealthResponse } from '../types/health';

const paymentClient = createServiceHttpClient('payment-service', env.paymentApiUrl);

export const paymentService = {
  async listMyPayments(signal?: AbortSignal): Promise<PaymentRecord[]> {
    const { data } = await paymentClient.get<PaymentRecord[]>('/api/v1/payments/me', { signal });
    return data;
  },

  async getPaymentByBookingId(bookingId: string, signal?: AbortSignal): Promise<PaymentRecord> {
    const { data } = await paymentClient.get<PaymentRecord>(`/api/v1/payments/booking/${bookingId}`, {
      signal,
    });
    return data;
  },

  async checkHealth(signal?: AbortSignal): Promise<{ data: ActuatorHealthResponse; requestId: string | null }> {
    const response = await paymentClient.get<ActuatorHealthResponse>('/actuator/health', { signal });
    return {
      data: response.data,
      requestId: (response.headers['x-request-id'] as string | undefined) ?? null,
    };
  },
};
