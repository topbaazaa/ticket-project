import { env } from '../config/env';
import { createServiceHttpClient } from './http/httpClient';
import type {
  CreateEventRequest,
  CreateTicketZoneRequest,
  EventDetail,
  EventItem,
  EventStatus,
  TicketZone,
} from '../types/event';
import type { ActuatorHealthResponse } from '../types/health';

const eventClient = createServiceHttpClient('event-service', env.eventApiUrl);

export const eventService = {
  async listEvents(
    params?: { status?: EventStatus | ''; keyword?: string },
    signal?: AbortSignal
  ): Promise<EventItem[]> {
    const query: Record<string, string> = {};
    if (params?.status) query.status = params.status;
    if (params?.keyword && params.keyword.trim()) query.keyword = params.keyword.trim();

    const { data } = await eventClient.get<EventItem[]>('/api/v1/events', {
      params: query,
      signal,
    });
    return data;
  },

  async getEventDetail(eventId: number, signal?: AbortSignal): Promise<EventDetail> {
    const { data } = await eventClient.get<EventDetail>(`/api/v1/events/${eventId}`, { signal });
    return data;
  },

  async createEvent(payload: CreateEventRequest): Promise<EventDetail> {
    const { data } = await eventClient.post<EventDetail>('/api/v1/events', payload);
    return data;
  },

  async addZone(eventId: number, payload: CreateTicketZoneRequest): Promise<TicketZone> {
    const { data } = await eventClient.post<TicketZone>(`/api/v1/events/${eventId}/zones`, payload);
    return data;
  },

  async checkHealth(signal?: AbortSignal): Promise<{ data: ActuatorHealthResponse; requestId: string | null }> {
    const response = await eventClient.get<ActuatorHealthResponse>('/actuator/health', { signal });
    return {
      data: response.data,
      requestId: (response.headers['x-request-id'] as string | undefined) ?? null,
    };
  },
};
