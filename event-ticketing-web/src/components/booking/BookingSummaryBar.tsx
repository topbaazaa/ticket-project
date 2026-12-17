import { CheckCircle2, Clock, Ticket, Wallet, XCircle } from 'lucide-react';
import type { BookingItem } from '../../types/booking';
import type { ZoneCatalogEntry } from '../../hooks/useMyBookings';

interface BookingSummaryBarProps {
  bookings: BookingItem[];
  zoneCatalog: Record<number, ZoneCatalogEntry>;
}

export function BookingSummaryBar({ bookings, zoneCatalog }: BookingSummaryBarProps) {
  const confirmed = bookings.filter((b) => b.status === 'CONFIRMED');
  const pending = bookings.filter((b) => b.status === 'PENDING_PAYMENT');
  const cancelled = bookings.filter((b) => b.status === 'CANCELLED');

  const confirmedTotalAmount = confirmed.reduce((sum, b) => {
    const unitPrice = zoneCatalog[b.zoneId]?.price ?? 0;
    return sum + unitPrice * b.qty;
  }, 0);

  const stats = [
    {
      label: 'รายการทั้งหมด',
      value: `${bookings.length} รายการ`,
      icon: Ticket,
      tone: 'bg-indigo-50 text-indigo-700',
    },
    {
      label: 'ยืนยันแล้ว (CONFIRMED)',
      value: `${confirmed.length} รายการ`,
      icon: CheckCircle2,
      tone: 'bg-emerald-50 text-emerald-700',
    },
    {
      label: 'รอชำระ / ยกเลิก',
      value: `${pending.length} รอ • ${cancelled.length} ยกเลิก`,
      icon: pending.length > 0 ? Clock : XCircle,
      tone: 'bg-amber-50 text-amber-700',
    },
    {
      label: 'ยอดรวมที่ยืนยันแล้ว',
      value: `฿${confirmedTotalAmount.toLocaleString('th-TH', { minimumFractionDigits: 2 })}`,
      icon: Wallet,
      tone: 'bg-slate-100 text-slate-900',
    },
  ];

  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      {stats.map((s) => {
        const Icon = s.icon;
        return (
          <div
            key={s.label}
            className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium text-slate-500">{s.label}</span>
              <span className={`rounded-lg p-1.5 ${s.tone}`}>
                <Icon className="h-4 w-4" />
              </span>
            </div>
            <div className="mt-2 text-lg font-extrabold text-slate-900">{s.value}</div>
          </div>
        );
      })}
    </div>
  );
}
