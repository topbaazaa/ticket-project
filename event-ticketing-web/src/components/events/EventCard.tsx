import { Link } from 'react-router-dom';
import { ArrowRight, CalendarDays, MapPin, User } from 'lucide-react';
import type { EventItem } from '../../types/event';
import { StatusBadge } from '../common/StatusBadge';

interface EventCardProps {
  event: EventItem;
}

export function EventCard({ event }: EventCardProps) {
  const formattedDate = new Date(event.eventDate).toLocaleString('th-TH', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });

  return (
    <article className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:border-indigo-300 hover:shadow-md">
      <div>
        <div className="mb-3 flex items-start justify-between gap-2">
          <span className="rounded-lg bg-indigo-50 px-2 py-0.5 font-mono text-xs font-semibold text-indigo-700">
            Event #{event.id}
          </span>
          <StatusBadge status={event.status} />
        </div>

        <h3 className="text-lg font-bold text-slate-900">{event.title}</h3>
        {event.description && (
          <p className="mt-1.5 line-clamp-2 text-sm text-slate-600">{event.description}</p>
        )}

        <div className="mt-4 space-y-1.5 text-xs text-slate-600">
          <div className="flex items-center gap-2">
            <MapPin className="h-4 w-4 shrink-0 text-slate-400" />
            <span>{event.venue}</span>
          </div>
          <div className="flex items-center gap-2">
            <CalendarDays className="h-4 w-4 shrink-0 text-slate-400" />
            <span>{formattedDate}</span>
          </div>
          <div className="flex items-center gap-2">
            <User className="h-4 w-4 shrink-0 text-slate-400" />
            <span>ผู้จัดงาน: {event.createdBy}</span>
          </div>
        </div>
      </div>

      <div className="mt-5 border-t border-slate-100 pt-4">
        <Link
          to={`/events/${event.id}`}
          className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700"
        >
          ดูโซนที่นั่งและจองตั๋ว
          <ArrowRight className="h-4 w-4" />
        </Link>
      </div>
    </article>
  );
}
