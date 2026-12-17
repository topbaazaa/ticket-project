import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, MapPin, RefreshCw } from 'lucide-react';
import { useEventDetail } from '../hooks/useEventDetail';
import { useBookingFlow } from '../hooks/useBookingFlow';
import { useAuth } from '../context/AuthContext';
import { ZoneSelectorCard } from '../components/events/ZoneSelectorCard';
import { BookingCheckoutPanel } from '../components/booking/BookingCheckoutPanel';
import { ErrorAlert } from '../components/common/ErrorAlert';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/StatusBadge';
import type { LockingMode } from '../types/booking';

export function EventDetailPage() {
  const { eventId } = useParams();
  const parsedId = Number(eventId);

  const { detail, isLoading, error, refetch } = useEventDetail(parsedId);
  const { isAuthenticated, openAuthModal } = useAuth();
  const bookingFlow = useBookingFlow(refetch);

  const [zoneQtyMap, setZoneQtyMap] = useState<Record<number, number>>({});

  // เลือกโซนแรกที่ยังมีที่นั่งว่างโดยอัตโนมัติเมื่อโหลดข้อมูลเสร็จ
  useEffect(() => {
    if (!detail || Object.keys(zoneQtyMap).length > 0) return;
    const firstAvailable = detail.zones.find((z) => z.remaining > 0);
    if (firstAvailable) {
      setZoneQtyMap({ [firstAvailable.id]: 1 });
    }
  }, [detail, zoneQtyMap]);

  const isMultiSelect = bookingFlow.mode === 'PESSIMISTIC';

  const handleModeChange = (nextMode: LockingMode) => {
    bookingFlow.setMode(nextMode);
    if (nextMode !== 'PESSIMISTIC') {
      const firstSelectedId = Object.keys(zoneQtyMap)[0];
      if (firstSelectedId) {
        const idNum = Number(firstSelectedId);
        setZoneQtyMap({ [idNum]: zoneQtyMap[idNum] });
      }
    }
  };

  const handleSelectZone = (zoneId: number) => {
    setZoneQtyMap((prev) => {
      if (isMultiSelect) {
        const next = { ...prev };
        if (next[zoneId]) {
          delete next[zoneId];
        } else {
          next[zoneId] = 1;
        }
        return next;
      }
      return { [zoneId]: prev[zoneId] || 1 };
    });
  };

  const handleQtyChange = (zoneId: number, qty: number) => {
    setZoneQtyMap((prev) => ({ ...prev, [zoneId]: qty }));
  };

  const selectedZones = useMemo(() => {
    if (!detail) return [];
    return detail.zones
      .filter((z) => (zoneQtyMap[z.id] ?? 0) > 0)
      .map((z) => ({
        zoneId: z.id,
        zoneName: z.zoneName,
        price: Number(z.price),
        qty: zoneQtyMap[z.id],
      }));
  }, [detail, zoneQtyMap]);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-3">
        <Link
          to="/"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 hover:text-indigo-600"
        >
          <ArrowLeft className="h-4 w-4" />
          กลับไปหน้ารายการอีเวนต์
        </Link>

        <button
          type="button"
          onClick={refetch}
          disabled={isLoading}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
          อัปเดตที่นั่งคงเหลือ
        </button>
      </div>

      {error && <ErrorAlert error={error} />}
      {isLoading && !detail && <LoadingSpinner label="กำลังโหลดรายละเอียดงานอีเวนต์และโซนที่นั่ง..." />}

      {detail && (
        <>
          <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <div className="mb-2 flex items-center gap-2">
                  <span className="rounded-lg bg-indigo-50 px-2 py-0.5 font-mono text-xs font-semibold text-indigo-700">
                    Event #{detail.event.id}
                  </span>
                  <StatusBadge status={detail.event.status} />
                </div>
                <h1 className="text-2xl font-extrabold text-slate-900">{detail.event.title}</h1>
                {detail.event.description && (
                  <p className="mt-2 text-sm text-slate-600">{detail.event.description}</p>
                )}
              </div>
            </div>

            <div className="mt-4 flex flex-wrap gap-5 border-t border-slate-100 pt-4 text-xs text-slate-600">
              <span className="inline-flex items-center gap-1.5">
                <MapPin className="h-4 w-4 text-indigo-500" />
                {detail.event.venue}
              </span>
              <span className="inline-flex items-center gap-1.5">
                <CalendarDays className="h-4 w-4 text-indigo-500" />
                {new Date(detail.event.eventDate).toLocaleString('th-TH', {
                  dateStyle: 'full',
                  timeStyle: 'short',
                })}
              </span>
            </div>
          </section>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <section className="space-y-3 lg:col-span-6">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-bold text-slate-900">
                  เลือกโซนที่นั่ง ({detail.zones.length} โซน)
                </h2>
                <span className="text-xs text-slate-500">
                  {isMultiSelect ? 'เลือกได้หลายโซนพร้อมกัน (Pessimistic)' : 'เลือกได้ 1 โซน'}
                </span>
              </div>

              <div className="space-y-3">
                {detail.zones.map((zone) => (
                  <ZoneSelectorCard
                    key={zone.id}
                    zone={zone}
                    selectedQty={zoneQtyMap[zone.id] ?? 0}
                    isMultiSelect={isMultiSelect}
                    onSelect={handleSelectZone}
                    onQtyChange={handleQtyChange}
                  />
                ))}
              </div>
            </section>

            <section className="lg:col-span-6">
              <BookingCheckoutPanel
                isAuthenticated={isAuthenticated}
                onRequireLogin={openAuthModal}
                mode={bookingFlow.mode}
                onModeChange={handleModeChange}
                selectedZones={selectedZones}
                idempotencyKey={bookingFlow.idempotencyKey}
                onRegenerateKey={bookingFlow.regenerateIdempotencyKey}
                isSubmitting={bookingFlow.isSubmitting}
                error={bookingFlow.error}
                lastBookings={bookingFlow.lastBookings}
                attemptLogs={bookingFlow.attemptLogs}
                onConfirmBooking={() =>
                  bookingFlow.submitBooking(
                    selectedZones.map((z) => ({ zoneId: z.zoneId, qty: z.qty }))
                  )
                }
                onReplaySameKey={() =>
                  bookingFlow.submitBooking(
                    selectedZones.map((z) => ({ zoneId: z.zoneId, qty: z.qty })),
                    { isDuplicateReplay: true }
                  )
                }
                onOptimisticStatusChange={bookingFlow.runOptimisticStatusUpdate}
              />
            </section>
          </div>
        </>
      )}
    </div>
  );
}
