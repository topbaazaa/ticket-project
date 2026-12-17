import { useState } from 'react';
import { Check, Copy, Terminal } from 'lucide-react';
import { useTrace } from '../../context/TraceContext';

export function RequestTraceBar() {
  const { latestTrace } = useTrace();
  const [copied, setCopied] = useState(false);

  if (!latestTrace) return null;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(latestTrace.requestId);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // ignore clipboard errors
    }
  };

  const isError =
    latestTrace.status === 'ERROR' ||
    (typeof latestTrace.status === 'number' && latestTrace.status >= 400);

  return (
    <div className="fixed inset-x-0 bottom-0 z-20 border-t border-slate-200 bg-slate-900/95 px-4 py-2 text-xs text-slate-200 backdrop-blur">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <Terminal className="h-3.5 w-3.5 text-indigo-400" />
          <span className="font-semibold text-slate-300">Latest X-Request-Id (MDC):</span>
          <code className="rounded bg-slate-800 px-2 py-0.5 font-mono text-indigo-300">
            {latestTrace.requestId}
          </code>
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1 rounded bg-slate-800 px-2 py-0.5 text-[11px] font-medium text-slate-200 hover:bg-slate-700"
          >
            {copied ? <Check className="h-3 w-3 text-emerald-400" /> : <Copy className="h-3 w-3" />}
            {copied ? 'คัดลอกแล้ว' : 'คัดลอก'}
          </button>
        </div>

        <div className="flex items-center gap-2 text-[11px] text-slate-400">
          <span className="rounded bg-slate-800 px-1.5 py-0.5 font-mono text-slate-200">
            {latestTrace.service}
          </span>
          <span className="font-mono">
            {latestTrace.method} {latestTrace.url}
          </span>
          <span
            className={`rounded px-1.5 py-0.5 font-semibold ${
              isError ? 'bg-rose-500/20 text-rose-300' : 'bg-emerald-500/20 text-emerald-300'
            }`}
          >
            {latestTrace.status}
          </span>
          <span>{latestTrace.durationMs}ms</span>
        </div>
      </div>
    </div>
  );
}
