import { AlertCircle, X } from 'lucide-react';
import type { NormalizedApiError } from '../../types/apiError';

interface ErrorAlertProps {
  error: NormalizedApiError | null;
  onDismiss?: () => void;
}

export function ErrorAlert({ error, onDismiss }: ErrorAlertProps) {
  if (!error || error.isCanceled) return null;

  return (
    <div
      role="alert"
      className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-rose-900 shadow-xs"
    >
      <div className="flex items-start gap-3">
        <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-rose-600" />
        <div className="min-w-0 flex-1 space-y-1">
          <div className="flex items-center justify-between gap-2">
            <h4 className="text-sm font-semibold">{error.title}</h4>
            {onDismiss && (
              <button
                type="button"
                onClick={onDismiss}
                className="rounded p-1 text-rose-500 hover:bg-rose-100 hover:text-rose-700"
                aria-label="ปิดข้อความแจ้งเตือน"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>
          <p className="text-sm text-rose-800">{error.message}</p>
          {error.detail && (
            <p className="text-xs text-rose-700/90 font-mono break-all">{error.detail}</p>
          )}
          {error.fieldErrors && Object.keys(error.fieldErrors).length > 0 && (
            <ul className="mt-2 list-disc space-y-0.5 pl-5 text-xs text-rose-800">
              {Object.entries(error.fieldErrors).map(([field, msg]) => (
                <li key={field}>
                  <span className="font-semibold">{field}</span>: {msg}
                </li>
              ))}
            </ul>
          )}
          {error.requestId && (
            <p className="pt-1 text-xs text-rose-700">
              X-Request-Id (MDC):{' '}
              <code className="rounded bg-rose-100 px-1.5 py-0.5 font-mono text-[11px]">
                {error.requestId}
              </code>
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
