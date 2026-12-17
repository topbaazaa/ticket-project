import { useMemo, useState } from 'react';
import { Bell, KeyRound, RefreshCw, Ticket, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useMyBookings } from '../hooks/useMyBookings';
import { BookingCard } from '../components/booking/BookingCard';
import { BookingSummaryBar } from '../components/booking/BookingSummaryBar';
import { IdorTesterCard } from '../components/booking/IdorTesterCard';
import { ErrorAlert } from '../components/common/ErrorAlert';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/StatusBadge';
import type { BookingStatus } from '../types/booking';

type FilterTab = 'ALL' | BookingStatus;

const QUICK_USERS = [
  { userId: 'user-1', role: 'USER', label: 'ดูรายการของ user-1' },
  { userId: 'user-2', role: 'USER', label: 'ดูรายการของ user-2' },
];

export function MyBookingsPage() {
  const { session, isAuthenticated, isIssuingToken, openAuthModal, loginWithDevToken } = useAuth();
  const {
    bookings,
    paymentsByBookingId,
    notifications,
    zoneCatalog,
    isLoading,
    updatingBookingId,
    error,
    refetch,
    updateBookingStatus,
  } = useMyBookings(isAuthenticated, session?.userId);

  const [statusFilter, setStatusFilter] = useState<FilterTab>('ALL');

  const filteredBookings = useMemo(() => {
    if (statusFilter === 'ALL') return bookings;
    return bookings.filter((b) => b.status === statusFilter);
  }, [bookings, statusFilter]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">
            ประวัติการจองของฉัน
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            ดึงข้อมูลผ่าน <code className="rounded bg-slate-200/70 px-1.5 py-0.5 text-xs">GET /api/v1/bookings/me</code>{' '}
            โดยอ้างอิง <code className="rounded bg-slate-200/70 px-1.5 py-0.5 text-xs">currentUserId</code> จาก Bearer Token เท่านั้น (ป้องกัน IDOR)
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {/* ปุ่มสลับ User 1-Click เพื่อเปรียบเทียบรายการของ user-1 กับ user-2 ได้ง่าย */}
          <div className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1 shadow-2xs">
            <Users className="mx-1.5 h-3.5 w-3.5 text-slate-400" />
            {QUICK_USERS.map((u) => {
              const active = session?.userId === u.userId;
              return (
                <button
                  key={u.userId}
                  type="button"
                  disabled={isIssuingToken}
                  onClick={() => loginWithDevToken(u.userId, u.role)}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition disabled:opacity-50 ${
                    active
                      ? 'bg-indigo-600 text-white shadow-2xs'
                      : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                  }`}
                >
                  {u.label}
                </button>
              );
            })}
          </div>

          {isAuthenticated && (
            <button
              type="button"
              onClick={refetch}
              disabled={isLoading}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
              รีเฟรช
            </button>
          )}
        </div>
      </div>

      {!isAuthenticated ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
          <KeyRound className="mx-auto h-10 w-10 text-slate-300" />
          <h2 className="mt-3 text-base font-bold text-slate-900">
            เลือกผู้ใช้ด้านบน (user-1 / user-2) หรือขอ JWT Token เพื่อดูรายการจอง
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            หน้าเว็บไม่ส่ง userId ไปใน Query/Body เพื่อป้องกัน IDOR — หลังบ้านจะตรวจสอบตัวตนจาก Token เท่านั้น
          </p>
          <div className="mt-5 flex flex-wrap items-center justify-center gap-2">
            <button
              type="button"
              disabled={isIssuingToken}
              onClick={() => loginWithDevToken('user-1', 'USER')}
              className="rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700"
            >
              เข้าใช้งานเป็น user-1
            </button>
            <button
              type="button"
              disabled={isIssuingToken}
              onClick={() => loginWithDevToken('user-2', 'USER')}
              className="rounded-xl border border-indigo-200 bg-indigo-50 px-4 py-2.5 text-sm font-semibold text-indigo-700 hover:bg-indigo-100"
            >
              เข้าใช้งานเป็น user-2
            </button>
            <button
              type="button"
              onClick={openAuthModal}
              className="rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              กำหนด Token เอง
            </button>
          </div>
        </div>
      ) : (
        <>
          {error && <ErrorAlert error={error} />}

          <BookingSummaryBar bookings={bookings} zoneCatalog={zoneCatalog} />

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <section className="space-y-4 lg:col-span-8">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
                  <Ticket className="h-4 w-4 text-indigo-600" />
                  รายการจองของ {session?.userId} ({filteredBookings.length})
                </h2>

                <div className="flex flex-wrap gap-1.5">
                  {(['ALL', 'CONFIRMED', 'PENDING_PAYMENT', 'CANCELLED'] as const).map((tab) => (
                    <button
                      key={tab}
                      type="button"
                      onClick={() => setStatusFilter(tab)}
                      className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                        statusFilter === tab
                          ? 'bg-slate-900 text-white'
                          : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
                      }`}
                    >
                      {tab === 'ALL' ? 'ทั้งหมด' : tab}
                    </button>
                  ))}
                </div>
              </div>

              {isLoading ? (
                <LoadingSpinner label="กำลังดึงรายการจอง ชื่องานอีเวนต์ และสถานะ Payment..." />
              ) : filteredBookings.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-white py-10 text-center text-sm text-slate-500">
                  ไม่พบรายการจองในสถานะที่เลือกสำหรับ {session?.userId}
                </div>
              ) : (
                <div className="space-y-3">
                  {filteredBookings.map((b) => (
                    <BookingCard
                      key={b.id}
                      booking={b}
                      zoneInfo={zoneCatalog[b.zoneId]}
                      payment={paymentsByBookingId[b.id]}
                      isUpdating={updatingBookingId === b.id}
                      onUpdateStatus={updateBookingStatus}
                    />
                  ))}
                </div>
              )}

              <IdorTesterCard />
            </section>

            <section className="space-y-3 lg:col-span-4">
              <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
                <Bell className="h-4 w-4 text-indigo-600" />
                แจ้งเตือน Kafka Fan-out ({notifications.length})
              </h2>

              <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
                <p className="mb-3 text-[11px] text-slate-500">
                  จาก <code className="font-mono">notification-service (8084)</code> กลุ่ม{' '}
                  <code className="font-mono">notification-group</code>
                </p>

                {notifications.length === 0 ? (
                  <div className="py-8 text-center text-xs text-slate-400">
                    ยังไม่มีการแจ้งเตือนสำหรับผู้ใช้นี้
                  </div>
                ) : (
                  <div className="max-h-[600px] space-y-2.5 overflow-y-auto pr-1">
                    {notifications.map((n) => (
                      <div
                        key={n.id}
                        className="rounded-xl border border-slate-100 bg-slate-50 p-3 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-semibold text-slate-900">{n.subject}</span>
                          <StatusBadge status={n.eventType} />
                        </div>
                        <p className="mt-1 text-slate-600">{n.messageSummary}</p>
                        <div className="mt-1.5 flex items-center justify-between text-[10px] text-slate-400">
                          <span>Channel: {n.channel}</span>
                          <span>{new Date(n.sentAt).toLocaleString('th-TH')}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </section>
          </div>
        </>
      )}
    </div>
  );
}
