import { Loader2 } from 'lucide-react';

interface LoadingSpinnerProps {
  label?: string;
}

export function LoadingSpinner({ label = 'กำลังโหลดข้อมูล...' }: LoadingSpinnerProps) {
  return (
    <div className="flex items-center justify-center gap-2.5 py-12 text-slate-600">
      <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
      <span className="text-sm font-medium">{label}</span>
    </div>
  );
}
