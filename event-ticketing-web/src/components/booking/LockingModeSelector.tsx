import { Cpu, Lock, RefreshCcw } from 'lucide-react';
import type { LockingMode } from '../../types/booking';

interface LockingModeSelectorProps {
  mode: LockingMode;
  onChange: (mode: LockingMode) => void;
}

const MODES: Array<{
  value: LockingMode;
  label: string;
  endpoint: string;
  description: string;
  icon: typeof Cpu;
}> = [
  {
    value: 'ATOMIC',
    label: 'Atomic SQL',
    endpoint: 'POST /api/v1/bookings/atomic',
    description: 'ตัดโควตาด้วย UPDATE ... WHERE remaining >= :qty เร็วและกันจองเกินสต็อก (เลือก 1 โซน)',
    icon: Cpu,
  },
  {
    value: 'PESSIMISTIC',
    label: 'Pessimistic Locking',
    endpoint: 'POST /api/v1/bookings/pessimistic',
    description: 'ล็อกแถวด้วย SELECT ... FOR UPDATE โดยเรียงลำดับ zoneId กัน Deadlock (เลือกได้หลายโซนพร้อมกัน)',
    icon: Lock,
  },
  {
    value: 'OPTIMISTIC_DEMO',
    label: 'Optimistic Locking Demo',
    endpoint: 'PATCH /api/v1/bookings/{id}/status',
    description: 'สร้างการจองแล้วเปิดปุ่มทดสอบอัปเดตสถานะด้วย @Version + @Retryable นอก @Transactional ทันที',
    icon: RefreshCcw,
  },
];

export function LockingModeSelector({ mode, onChange }: LockingModeSelectorProps) {
  return (
    <div className="space-y-2">
      <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
        เลือกโหมด Concurrency & Locking ที่ต้องการทดสอบ
      </div>
      <div className="grid gap-2">
        {MODES.map((item) => {
          const Icon = item.icon;
          const active = mode === item.value;
          return (
            <button
              key={item.value}
              type="button"
              onClick={() => onChange(item.value)}
              className={`rounded-xl border p-3 text-left transition ${
                active
                  ? 'border-indigo-600 bg-indigo-50 ring-1 ring-indigo-600'
                  : 'border-slate-200 bg-white hover:border-slate-300'
              }`}
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 font-semibold text-slate-900">
                  <Icon className={`h-4 w-4 ${active ? 'text-indigo-600' : 'text-slate-400'}`} />
                  <span className="text-sm">{item.label}</span>
                </div>
                <code className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] text-slate-600">
                  {item.endpoint}
                </code>
              </div>
              <p className="mt-1 text-xs text-slate-600">{item.description}</p>
            </button>
          );
        })}
      </div>
    </div>
  );
}
