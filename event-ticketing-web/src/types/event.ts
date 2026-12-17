export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELLED';

export interface EventItem {
  id: number;
  title: string;
  description: string | null;
  venue: string;
  eventDate: string;
  status: EventStatus;
  createdBy: string;
  createdAt: string;
}

export interface TicketZone {
  id: number;
  eventId: number;
  zoneName: string;
  price: number;
  capacity: number;
  remaining: number;
  version: number;
}

export interface EventDetail {
  event: EventItem;
  zones: TicketZone[];
}

export interface CreateTicketZoneRequest {
  zoneName: string;
  price: number;
  capacity: number;
}

export interface CreateEventRequest {
  title: string;
  description?: string;
  venue: string;
  eventDate: string;
  zones?: CreateTicketZoneRequest[];
}
