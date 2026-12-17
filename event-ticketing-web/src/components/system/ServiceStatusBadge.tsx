import { ExternalLink, Server } from 'lucide-react';
import type { ServiceHealthSnapshot } from '../../types/health';
import { StatusBadge } from '../common/StatusBadge';

interface ServiceStatusBadgeProps {
  service: ServiceHealthSnapshot;
}

export function ServiceStatusBadge({ service }: ServiceStatusBadgeProps) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <div
            className={`flex h-10 w-10 items-center justify-center rounded-xl ${
              service.status === 'UP'
                ? 'bg-emerald-50 text-emerald-600'
                : 'bg-rose-50 text-rose-600'
            }`}
          >
            <Server className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-base font-bold text-slate-900">{service.name}</h3>
            <p className="font-mono text-xs text-slate-500">{service.baseUrl}</p>
          </div>
        </div>
        <StatusBadge status={service.status} />
      </div>

      <p className="mt-3 text-xs text-slate-600">{service.architecture}</p>

      <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3 text-xs">
        <div className="space-x-3 text-slate-500">
          <span>
            Port: <strong className="text-slate-800">{service.port}</strong>
          </span>
          <span>
            Latency: <strong className="text-slate-800">{service.latencyMs}ms</strong>
          </span>
        </div>

        <a
          href={service.swaggerUrl}
          target="_blank"
          rel="noreferrer"
          className="inline-flex items-center gap-1 font-semibold text-indigo-600 hover:text-indigo-800"
        >
          Swagger UI
          <ExternalLink className="h-3.5 w-3.5" />
        </a>
      </div>

      {service.requestId && (
        <div className="mt-2 truncate font-mono text-[11px] text-slate-400">
          MDC X-Request-Id: {service.requestId}
        </div>
      )}
      {service.errorMessage && (
        <div className="mt-2 rounded-lg bg-rose-50 px-2.5 py-1.5 text-xs text-rose-700">
          {service.errorMessage}
        </div>
      )}
    </div>
  );
}
