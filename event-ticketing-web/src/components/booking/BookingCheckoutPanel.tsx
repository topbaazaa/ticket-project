import { CheckCircle2, Fingerprint, KeyRound, Repeat, RotateCcw, Send, ShieldAlert } from 'lucide-react';
import type { BookingItem, BookingStatus, LockingMode } from '../../types/booking';
import type { NormalizedApiError } from '../../types/apiError';
import type { BookingAttemptLog } from '../../hooks/useBookingFlow';
import { LockingModeSelector } from './LockingModeSelector';
import { ErrorAlert } from '../common/ErrorAlert';
import { StatusBadge } from '../common/StatusBadge';

interface BookingCheckoutPanelProps {
  isAuthenticated: boolean;
  onRequireLogin: () => void;
  mode: LockingMode;
  onModeChange: (mode: LockingMode) => void;
  selectedZones: Array<{ zoneId: number; zoneName: string; price: number; qty: number }>;
  idempotencyKey: string;
  onRegenerateKey: () => void;
  isSubmitting: boolean;
  error: NormalizedApiError | null;
  lastBookings: BookingItem[];
  attemptLogs: BookingAttemptLog[];
  onConfirmBooking: () => void;
  onReplaySameKey: () => void;
  onOptimisticStatusChange: (bookingId: string, status: BookingStatus) => void;
}

export function BookingCheckoutPanel({
  isAuthenticated,
  onRequireLogin,
  mode,
  onModeChange,
  selectedZones,
  idempotencyKey,
  onRegenerateKey,
  isSubmitting,
  error,
  lastBookings,
  attemptLogs,
  onConfirmBooking,
  onReplaySameKey,
  onOptimisticStatusChange,
}: BookingCheckoutPanelProps) {
  const totalAmount = selectedZones.reduce((acc, item) => acc + item.price * item.qty, 0);

  return (
    <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
      <LockingModeSelector mode={mode} onChange={onModeChange} />

      <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-700">
            <Fingerprint className="h-4 w-4 text-indigo-600" />
            Idempotency-Key (UUID)
          </div>
          <button
            type="button"
            onClick={onRegenerateKey}
            disabled={isSubmitting}
            className="inline-flex items-center gap-1 rounded-lg bg-white px-2 py-1 text-[11px] font-semibold text-slate-700 ring-1 ring-slate-200 hover:bg-slate-100 disabled:opacity-50"
          >
            <RotateCcw className="h-3 w-3" />
            สร้าง Key ใหม่ (เริ่มรายการใหม่)
          </button>
        </div>
        <code className="mt-1.5 block break-all rounded-lg bg-white px-2.5 py-1.5 font-mono text-xs text-indigo-700 ring-1 ring-slate-200">
          {idempotencyKey}
        </code>
        <p className="mt-1.5 text-[11px] text-slate-500">
          ระบบจะแนบ Header <code className="font-mono">Idempotency-Key</code> นี้ไปกับคำขอจอง
          หากยิงซ้ำด้วย Key เดิม หลังบ้านจะคืน Booking เดิมโดยไม่ตัดโควตาซ้ำ
        </p>
      </div>

      <div className="rounded-xl border border-slate-200 p-3.5">
        <div className="text-xs font-semibold text-slate-700">สรุปรายการที่เลือก</div>
        {selectedZones.length === 0 ? (
          <p className="mt-1.5 text-xs text-slate-500">กรุณาเลือกโซนที่นั่งทางด้านซ้าย</p>
        ) : (
          <div className="mt-2 space-y-1.5">
            {selectedZones.map((item) => (
              <div key={item.zoneId} className="flex items-center justify-between text-xs">
                <span className="text-slate-700">
                  Zone #{item.zoneId} {item.zoneName} × {item.qty}
                </span>
                <span className="font-semibold text-slate-900">
                  ฿{(item.price * item.qty).toLocaleString('th-TH', { minimumFractionDigits: 2 })}
                </span>
              </div>
            ))}
            <div className="flex items-center justify-between border-t border-slate-100 pt-2 text-sm font-bold text-indigo-700">
              <span>ยอดรวมประมาณการ</span>
              <span>฿{totalAmount.toLocaleString('th-TH', { minimumFractionDigits: 2 })}</span>
            </div>
            <p className="text-[11px] text-slate-500">
              Tip: จอง 1–9 ใบ → Payment สำเร็จ (`COMPLETED`), จอง 10–18 ใบ → จำลอง Payment ล้มเหลว + คืนสต็อก,
              จอง 19 ใบ → จำลอง Gateway Timeout เพื่อทดสอบ Kafka Retry → DLT
            </p>
          </div>
        )}
      </div>

      {error && <ErrorAlert error={error} />}

      {!isAuthenticated ? (
        <button
          type="button"
          onClick={onRequireLogin}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-slate-900 px-4 py-3 text-sm font-semibold text-white hover:bg-slate-800"
        >
          <KeyRound className="h-4 w-4" />
          เข้าสู่ระบบ / ขอ JWT Token ก่อนจองตั๋ว
        </button>
      ) : (
        <div className="space-y-2">
          {/* ปิดปุ่ม (disabled={isSubmitting}) ขณะรอ Response ป้องกันการกดเบิ้ล */}
          <button
            type="button"
            disabled={isSubmitting || selectedZones.length === 0}
            onClick={onConfirmBooking}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-3 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            <Send className="h-4 w-4" />
            {isSubmitting ? 'กำลังส่งคำขอจอง...' : 'ยืนยันการจอง'}
          </button>

          {lastBookings.length > 0 && (
            <button
              type="button"
              disabled={isSubmitting}
              onClick={onReplaySameKey}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl border border-amber-300 bg-amber-50 px-4 py-2.5 text-xs font-semibold text-amber-900 transition hover:bg-amber-100 disabled:opacity-50"
            >
              <Repeat className="h-4 w-4 text-amber-700" />
              ทดสอบยิงซ้ำด้วย Idempotency-Key เดิม (Idempotency Test)
            </button>
          )}
        </div>
      )}

      {lastBookings.length > 0 && (
        <div className="space-y-3 rounded-xl border border-emerald-200 bg-emerald-50/70 p-4">
          <div className="flex items-center gap-2 text-sm font-bold text-emerald-900">
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            ผลการจองล่าสุด ({lastBookings.length} รายการ)
          </div>

          {lastBookings.map((b) => (
            <div key={b.id} className="rounded-xl bg-white p-3 text-xs shadow-2xs">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <code className="font-mono font-semibold text-slate-800">{b.id}</code>
                <StatusBadge status={b.status} />
              </div>
              <div className="mt-1.5 flex flex-wrap gap-3 text-slate-600">
                <span>Zone #{b.zoneId}</span>
                <span>จำนวน {b.qty} ใบ</span>
                <span>Strategy: {b.lockingStrategy}</span>
                <span>@Version: {b.version}</span>
              </div>

              {mode === 'OPTIMISTIC_DEMO' && (
                <div className="mt-3 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-2.5">
                  <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-indigo-700">
                    <ShieldAlert className="h-3.5 w-3.5" />
                    ทดสอบ Optimistic Locking (@Version + @Retryable):
                  </span>
                  <button
                    type="button"
                    disabled={isSubmitting || b.status === 'CONFIRMED'}
                    onClick={() => onOptimisticStatusChange(b.id, 'CONFIRMED')}
                    className="rounded-lg bg-emerald-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-emerald-700 disabled:opacity-40"
                  >
                    PATCH → CONFIRMED
                  </button>
                  <button
                    type="button"
                    disabled={isSubmitting || b.status === 'CANCELLED'}
                    onClick={() => onOptimisticStatusChange(b.id, 'CANCELLED')}
                    className="rounded-lg bg-rose-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-rose-700 disabled:opacity-40"
                  >
                    PATCH → CANCELLED (คืนสต็อก)
                  </button>
                </div>
              )}
            </div>
          ))}

          {attemptLogs.length > 0 && (
            <div className="space-y-1 border-t border-emerald-200/80 pt-2">
              <div className="text-[11px] font-semibold text-emerald-900">
                บันทึกการยิงด้วย Key นี้ ({attemptLogs.length} ครั้ง):
              </div>
              {attemptLogs.map((entry) => (
                <div
                  key={`${entry.attempt}-${entry.timestamp}`}
                  className="flex flex-wrap items-center justify-between gap-1 text-[11px] text-emerald-800"
                >
                  <span>
                    ครั้งที่ {entry.attempt} {entry.isDuplicateReplay ? '(ยิงซ้ำ Key เดิม)' : '(ครั้งแรก)'} →{' '}
                    <code className="font-mono">{entry.bookingIds[0]?.slice(0, 13)}...</code>
                  </span>
                  <span>{entry.timestamp}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
