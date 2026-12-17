import { RefreshCw, Search } from 'lucide-react';
import type { EventStatus } from '../../types/event';

interface EventSearchBarProps {
  keyword: string;
  onKeywordChange: (value: string) => void;
  statusFilter: EventStatus | '';
  onStatusFilterChange: (value: EventStatus | '') => void;
  onRefresh: () => void;
  isLoading: boolean;
}

export function EventSearchBar({
  keyword,
  onKeywordChange,
  statusFilter,
  onStatusFilterChange,
  onRefresh,
  isLoading,
}: EventSearchBarProps) {
  return (
    <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
      <div className="relative min-w-[220px] flex-1">
        <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
        <input
          type="text"
          value={keyword}
          onChange={(e) => onKeywordChange(e.target.value)}
          placeholder="ค้นหาชื่องานอีเวนต์หรือสถานที่จัดงาน..."
          className="w-full rounded-xl border border-slate-300 py-2 pr-3 pl-9 text-sm focus:border-indigo-500 focus:outline-none"
        />
      </div>

      <select
        value={statusFilter}
        onChange={(e) => onStatusFilterChange(e.target.value as EventStatus | '')}
        className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-indigo-500 focus:outline-none"
      >
        <option value="">ทุกสถานะ</option>
        <option value="PUBLISHED">PUBLISHED</option>
        <option value="DRAFT">DRAFT</option>
        <option value="CANCELLED">CANCELLED</option>
      </select>

      <button
        type="button"
        onClick={onRefresh}
        disabled={isLoading}
        className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
      >
        <RefreshCw className={`h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
        รีเฟรช
      </button>
    </div>
  );
}
