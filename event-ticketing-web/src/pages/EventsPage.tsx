import { useState } from 'react';
import { Calendar, Plus } from 'lucide-react';
import { useEvents } from '../hooks/useEvents';
import { useAuth } from '../context/AuthContext';
import { EventSearchBar } from '../components/events/EventSearchBar';
import { EventCard } from '../components/events/EventCard';
import { CreateEventModal } from '../components/events/CreateEventModal';
import { ErrorAlert } from '../components/common/ErrorAlert';
import { LoadingSpinner } from '../components/common/LoadingSpinner';

export function EventsPage() {
  const {
    events,
    statusFilter,
    setStatusFilter,
    keyword,
    setKeyword,
    isLoading,
    error,
    refetch,
    createEvent,
  } = useEvents();
  const { isAuthenticated, openAuthModal } = useAuth();
  const [isCreateOpen, setIsCreateOpen] = useState(false);

  const handleOpenCreate = () => {
    if (!isAuthenticated) {
      openAuthModal();
      return;
    }
    setIsCreateOpen(true);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">
            รายการงานอีเวนต์ทั้งหมด
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            ดึงข้อมูลจาก <code className="rounded bg-slate-200/70 px-1.5 py-0.5 text-xs">event-service (8081)</code>{' '}
            ด้วย Parameterized SQL (`NamedParameterJdbcTemplate` + `RowMapper`)
          </p>
        </div>

        <button
          type="button"
          onClick={handleOpenCreate}
          className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-xs hover:bg-indigo-700"
        >
          <Plus className="h-4 w-4" />
          สร้างงานอีเวนต์ใหม่
        </button>
      </div>

      <EventSearchBar
        keyword={keyword}
        onKeywordChange={setKeyword}
        statusFilter={statusFilter}
        onStatusFilterChange={setStatusFilter}
        onRefresh={refetch}
        isLoading={isLoading}
      />

      {error && <ErrorAlert error={error} />}

      {isLoading ? (
        <LoadingSpinner label="กำลังโหลดรายการงานอีเวนต์..." />
      ) : events.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white py-14 text-center">
          <Calendar className="mx-auto h-10 w-10 text-slate-300" />
          <p className="mt-3 text-sm font-semibold text-slate-700">ไม่พบงานอีเวนต์ที่ตรงกับเงื่อนไข</p>
          <p className="mt-1 text-xs text-slate-500">ลองล้างคำค้นหาหรือสร้างงานอีเวนต์ใหม่</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {events.map((ev) => (
            <EventCard key={ev.id} event={ev} />
          ))}
        </div>
      )}

      <CreateEventModal
        isOpen={isCreateOpen}
        onClose={() => setIsCreateOpen(false)}
        onCreate={createEvent}
      />
    </div>
  );
}
