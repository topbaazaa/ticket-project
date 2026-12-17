import { env } from '../config/env';
import { createServiceHttpClient } from './http/httpClient';
import type { DevTokenRequest, DevTokenResponse } from '../types/auth';

const authClient = createServiceHttpClient('booking-service', env.bookingApiUrl);

export const authService = {
  async issueDevToken(payload: DevTokenRequest): Promise<DevTokenResponse> {
    const { data } = await authClient.post<DevTokenResponse>('/api/v1/auth/dev-token', payload);
    return data;
  },
};
