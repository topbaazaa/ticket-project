import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarDays, Check, Copy, CreditCard, MapPin, Ticket, XCircle } from 'lucide-react';
import type { BookingItem, BookingStatus } from '../../types/booking';
import type { PaymentRecord } from '../../types/payment';
import type { ZoneCatalogEntry } from '../../hooks/useMyBookings';
import { StatusBadge } from '../common/StatusBadge';

interface BookingCardProps {
  booking: BookingItem;
  zoneInfo?: ZoneCatalogEntry;
  payment?: PaymentRecord;
  isUpdating: boolean;
  onUpdateStatus: (bookingId: string, status: BookingStatus) => void;
}

const STRATEGY_LABEL: Record<string, string> = {
  ATOMIC_SQL: 'Atomic SQL',
  PESSIMISTIC_FOR_UPDATE: 'Pessimistic Lock',
};

export function BookingCard({
  booking,
  zoneInfo,
  payment,
  isUpdating,
  onUpdateStatus,
}: BookingCardProps) {
  const [copied, setCopied] = useState(false);

  const handleCopyId = async () => {
    try {
      await navigator.clipboard.writeText(booking.id);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      // ignore
    }
  };

  const totalPrice = zoneInfo ? zoneInfo.price * booking.qty : null;
  const createdLabel = new Date(booking.createdAt).toLocaleString('th-TH', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });

  return (
    <article className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs transition hover:border-slate-300">
      {/* Header: Event Title + Status + Total Price */}
      <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 bg-slate-50/70 px-5 py-4">
        <div className="min-w-0 flex-1 space-y-1">
          <div className="flex flex-wrap items-center gap-2">
            <StatusBadge status={booking.status} />
            <span className="rounded-md bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-700">
              {STRATEGY_LABEL[booking.lockingStrategy] || booking.lockingStrategy}
            </span>
            <span className="text-[11px] text-slate-400">จองเมื่อ {createdLabel}</span>
          </div>

          {zoneInfo ? (
            <Link
              to={`/events/${zoneInfo.eventId}`}
              className="block text-base font-bold text-slate-900 hover:text-indigo-600"
            >
              {zoneInfo.eventTitle}
            </Link>
          ) : (
            <div className="text-base font-bold text-slate-900">Ticket Zone #{booking.zoneId}</div>
          )}

          {zoneInfo && (
            <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500">
              <span className="inline-flex items-center gap-1">
                <MapPin className="h-3.5 w-3.5 text-slate-400" />
                {zoneInfo.venue}
              </span>
              <span className="inline-flex items-center gap-1">
                <CalendarDays className="h-3.5 w-3.5 text-slate-400" />
                {new Date(zoneInfo.eventDate).toLocaleString('th-TH', {
                  dateStyle: 'medium',
                  timeStyle: 'short',
                })}
              </span>
            </div>
          )}
        </div>

        <div className="text-right">
          <div className="inline-flex items-center gap-1 rounded-xl bg-white px-3 py-1.5 ring-1 ring-slate-200">
            <Ticket className="h-4 w-4 text-indigo-600" />
            <span className="text-sm font-bold text-slate-900">
              {zoneInfo ? zoneInfo.zoneName : `Zone #${booking.zoneId}`}
            </span>
            <span className="text-xs font-semibold text-indigo-600">× {booking.qty} ใบ</span>
          </div>
          {totalPrice !== null && (
            <div className="mt-1.5 text-base font-extrabold text-indigo-700">
              ฿{totalPrice.toLocaleString('th-TH', { minimumFractionDigits: 2 })}
            </div>
          )}
        </div>
      </div>

      {/* Body: Payment status + Technical metadata + Action */}
      <div className="space-y-3 px-5 py-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
          <div className="flex flex-wrap items-center gap-2">
            <CreditCard className="h-4 w-4 text-slate-400" />
            <span className="font-medium text-slate-600">การชำระเงิน:</span>
            {payment ? (
              <>
                <StatusBadge status={payment.status} />
                {payment.gatewayReference && (
                  <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[11px] text-slate-700">
                    {payment.gatewayReference}
                  </code>
                )}
                {payment.failureReason && (
                  <span className="font-medium text-rose-600">({payment.failureReason})</span>
                )}
              </>
            ) : (
              <span className="text-slate-400">กำลังรอ Kafka (payment-group) ประมวลผล...</span>
            )}
          </div>

          {booking.status !== 'CANCELLED' && (
            <button
              type="button"
              disabled={isUpdating}
              onClick={() => onUpdateStatus(booking.id, 'CANCELLED')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-50"
            >
              <XCircle className="h-3.5 w-3.5" />
              {isUpdating ? 'กำลังยกเลิก...' : 'ยกเลิกตั๋ว (คืนสต็อก)'}
            </button>
          )}
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-50 px-3 py-2 text-[11px] text-slate-500">
          <div className="flex flex-wrap items-center gap-2">
            <span>Booking ID:</span>
            <code className="font-mono text-slate-700">{booking.id}</code>
            <button
              type="button"
              onClick={handleCopyId}
              className="inline-flex items-center gap-1 rounded bg-white px-2 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200 hover:bg-slate-100"
              title="คัดลอก Booking ID เพื่อนำไปทดสอบ IDOR"
            >
              {copied ? <Check className="h-3 w-3 text-emerald-600" /> : <Copy className="h-3 w-3" />}
              {copied ? 'คัดลอกแล้ว' : 'คัดลอก ID'}
            </button>
          </div>
          <span className="font-mono">
            Zone #{booking.zoneId} • @Version={booking.version}
          </span>
        </div>
      </div>
    </article>
  );
}
