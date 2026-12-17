import { CheckCircle2, Layers } from 'lucide-react';
import type { TicketZone } from '../../types/event';

interface ZoneSelectorCardProps {
  zone: TicketZone;
  selectedQty: number;
  isMultiSelect: boolean;
  onSelect: (zoneId: number) => void;
  onQtyChange: (zoneId: number, qty: number) => void;
}

export function ZoneSelectorCard({
  zone,
  selectedQty,
  isMultiSelect,
  onSelect,
  onQtyChange,
}: ZoneSelectorCardProps) {
  const isSelected = selectedQty > 0;
  const soldOut = zone.remaining <= 0;
  const ratio = zone.capacity > 0 ? Math.round((zone.remaining / zone.capacity) * 100) : 0;

  return (
    <div
      className={`rounded-2xl border p-4 transition ${
        isSelected
          ? 'border-indigo-500 bg-indigo-50/40 ring-1 ring-indigo-500'
          : 'border-slate-200 bg-white hover:border-slate-300'
      }`}
    >
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <div className="flex items-center gap-2">
            <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[11px] font-semibold text-slate-600">
              Zone #{zone.id}
            </span>
            <h4 className="text-base font-bold text-slate-900">{zone.zoneName}</h4>
          </div>
          <p className="mt-1 text-lg font-extrabold text-indigo-700">
            ฿{Number(zone.price).toLocaleString('th-TH', { minimumFractionDigits: 2 })}
          </p>
        </div>

        <div className="text-right">
          <div className="text-xs font-medium text-slate-500">ที่นั่งคงเหลือ</div>
          <div className={`text-sm font-bold ${soldOut ? 'text-rose-600' : 'text-emerald-700'}`}>
            {zone.remaining} / {zone.capacity}
          </div>
          <div className="font-mono text-[11px] text-slate-400">version={zone.version}</div>
        </div>
      </div>

      <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-slate-200">
        <div
          className={`h-full rounded-full transition-all ${
            ratio > 40 ? 'bg-emerald-500' : ratio > 15 ? 'bg-amber-500' : 'bg-rose-500'
          }`}
          style={{ width: `${ratio}%` }}
        />
      </div>

      <div className="mt-4 flex items-center justify-between gap-3">
        <button
          type="button"
          disabled={soldOut}
          onClick={() => onSelect(zone.id)}
          className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${
            isSelected
              ? 'bg-indigo-600 text-white hover:bg-indigo-700'
              : 'border border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          {isSelected ? (
            <>
              <CheckCircle2 className="h-3.5 w-3.5" />
              {isMultiSelect ? 'เลือกแล้ว (คลิกเพื่อยกเลิก)' : 'กำลังเลือกโซนนี้'}
            </>
          ) : (
            <>
              <Layers className="h-3.5 w-3.5" />
              {soldOut ? 'เต็มแล้ว' : 'เลือกโซนนี้'}
            </>
          )}
        </button>

        {isSelected && (
          <div className="flex items-center gap-2">
            <label htmlFor={`qty-${zone.id}`} className="text-xs font-medium text-slate-600">
              จำนวน (1–20):
            </label>
            <input
              id={`qty-${zone.id}`}
              type="number"
              min={1}
              max={Math.min(20, Math.max(1, zone.remaining))}
              value={selectedQty}
              onChange={(e) => {
                const parsed = Number.parseInt(e.target.value, 10);
                if (!Number.isNaN(parsed) && parsed >= 1 && parsed <= 20) {
                  onQtyChange(zone.id, parsed);
                }
              }}
              className="w-20 rounded-lg border border-indigo-300 bg-white px-2.5 py-1 text-center text-sm font-semibold text-slate-900 focus:border-indigo-500 focus:outline-none"
            />
          </div>
        )}
      </div>
    </div>
  );
}
