interface StatusBadgeProps {
  status: string;
}

const STYLE_MAP: Record<string, string> = {
  PUBLISHED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  CONFIRMED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  COMPLETED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  UP: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PENDING_PAYMENT: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  DRAFT: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  CANCELLED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  FAILED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  DOWN: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export function StatusBadge({ status }: StatusBadgeProps) {
  const classes =
    STYLE_MAP[status] || 'bg-indigo-50 text-indigo-700 ring-indigo-600/20';

  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${classes}`}
    >
      {status}
    </span>
  );
}
