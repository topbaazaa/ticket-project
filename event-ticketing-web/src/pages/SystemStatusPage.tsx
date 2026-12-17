import { RefreshCw, Terminal, Trash2 } from 'lucide-react';
import { useSystemHealth } from '../hooks/useSystemHealth';
import { useTrace } from '../context/TraceContext';
import { ServiceStatusBadge } from '../components/system/ServiceStatusBadge';
import { LoadingSpinner } from '../components/common/LoadingSpinner';

export function SystemStatusPage() {
  const { services, isLoading, refetch } = useSystemHealth();
  const { traces, clearTraces } = useTrace();

  const upCount = services.filter((s) => s.status === 'UP').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold tracking-tight text-slate-900">
            สถานะ Microservices & Request Trace (MDC)
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            ตรวจสอบ <code className="rounded bg-slate-200/70 px-1.5 py-0.5 text-xs">/actuator/health</code> ของทั้ง 4 Services
            และดูรายการ <code className="rounded bg-slate-200/70 px-1.5 py-0.5 text-xs">X-Request-Id</code> ล่าสุดที่ส่งออกไป
          </p>
        </div>

        <button
          type="button"
          onClick={refetch}
          disabled={isLoading}
          className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
          เช็ก Health ใหม่ ({upCount}/{services.length || 4} UP)
        </button>
      </div>

      {isLoading && services.length === 0 ? (
        <LoadingSpinner label="กำลังตรวจสอบสถานะทั้ง 4 Microservices..." />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {services.map((svc) => (
            <ServiceStatusBadge key={svc.serviceKey} service={svc} />
          ))}
        </div>
      )}

      <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <div className="mb-3 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Terminal className="h-4 w-4 text-indigo-600" />
            <h2 className="text-base font-bold text-slate-900">
              ประวัติ X-Request-Id ล่าสุด ({traces.length})
            </h2>
          </div>
          {traces.length > 0 && (
            <button
              type="button"
              onClick={clearTraces}
              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
            >
              <Trash2 className="h-3.5 w-3.5" />
              ล้างประวัติ
            </button>
          )}
        </div>

        {traces.length === 0 ? (
          <p className="py-6 text-center text-xs text-slate-400">ยังไม่มีประวัติคำขอ</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2 pr-3 font-semibold">X-Request-Id (MDC)</th>
                  <th className="py-2 pr-3 font-semibold">Service</th>
                  <th className="py-2 pr-3 font-semibold">Endpoint</th>
                  <th className="py-2 pr-3 font-semibold">Status</th>
                  <th className="py-2 pr-3 font-semibold">Latency</th>
                  <th className="py-2 font-semibold">Idempotency-Key</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 font-mono">
                {traces.map((t, idx) => (
                  <tr key={`${t.requestId}-${idx}`} className="hover:bg-slate-50">
                    <td className="py-2 pr-3 text-indigo-700">{t.requestId}</td>
                    <td className="py-2 pr-3 text-slate-700">{t.service}</td>
                    <td className="py-2 pr-3 text-slate-600">
                      {t.method} {t.url}
                    </td>
                    <td className="py-2 pr-3">
                      <span
                        className={`rounded px-1.5 py-0.5 font-semibold ${
                          t.status === 'ERROR' || (typeof t.status === 'number' && t.status >= 400)
                            ? 'bg-rose-100 text-rose-700'
                            : 'bg-emerald-100 text-emerald-700'
                        }`}
                      >
                        {t.status}
                      </span>
                    </td>
                    <td className="py-2 pr-3 text-slate-500">{t.durationMs}ms</td>
                    <td className="py-2 text-slate-500">{t.idempotencyKey || '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
