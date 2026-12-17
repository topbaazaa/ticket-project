import { useState, type FormEvent } from 'react';
import { ShieldAlert, Search } from 'lucide-react';
import { bookingService } from '../../services/bookingService';
import { normalizeApiError } from '../../services/http/errorNormalizer';
import type { BookingItem } from '../../types/booking';
import type { NormalizedApiError } from '../../types/apiError';
import { ErrorAlert } from '../common/ErrorAlert';
import { StatusBadge } from '../common/StatusBadge';

export function IdorTesterCard() {
  const [bookingId, setBookingId] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [result, setResult] = useState<BookingItem | null>(null);
  const [error, setError] = useState<NormalizedApiError | null>(null);

  const handleLookup = async (e: FormEvent) => {
    e.preventDefault();
    if (!bookingId.trim()) return;
    setIsLoading(true);
    setError(null);
    setResult(null);
    try {
      const data = await bookingService.getBookingById(bookingId.trim());
      setResult(data);
    } catch (err) {
      setError(normalizeApiError(err));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="rounded-2xl border border-amber-200 bg-amber-50/50 p-5">
      <div className="flex items-center gap-2 text-sm font-bold text-amber-900">
        <ShieldAlert className="h-4 w-4 text-amber-600" />
        เครื่องมือทดสอบป้องกัน IDOR (GET /api/v1/bookings/{'{bookingId}'})
      </div>
      <p className="mt-1 text-xs text-amber-800">
        ลองคัดลอก Booking ID ของ <strong>user-1</strong> แล้วสลับ Token เป็น <strong>user-2</strong>{' '}
        จากนั้นกดค้นหาด้านล่าง — ระบบหลังบ้านจะต้องปฏิเสธด้วย <strong>403 Forbidden</strong>
      </p>

      <form onSubmit={handleLookup} className="mt-3 flex flex-wrap gap-2">
        <input
          type="text"
          value={bookingId}
          onChange={(e) => setBookingId(e.target.value)}
          placeholder="วาง Booking ID (UUID) ที่ต้องการทดสอบ..."
          className="min-w-[240px] flex-1 rounded-xl border border-amber-300 bg-white px-3 py-2 font-mono text-xs focus:border-amber-500 focus:outline-none"
        />
        <button
          type="submit"
          disabled={isLoading || !bookingId.trim()}
          className="inline-flex items-center gap-1.5 rounded-xl bg-amber-600 px-4 py-2 text-xs font-semibold text-white hover:bg-amber-700 disabled:opacity-50"
        >
          <Search className="h-3.5 w-3.5" />
          {isLoading ? 'กำลังตรวจสอบ...' : 'ทดสอบดึงข้อมูล'}
        </button>
      </form>

      {error && (
        <div className="mt-3">
          <ErrorAlert error={error} />
        </div>
      )}

      {result && (
        <div className="mt-3 rounded-xl border border-emerald-200 bg-white p-3 text-xs">
          <div className="flex items-center justify-between">
            <span className="font-semibold text-emerald-800">เข้าถึงสำเร็จ (เจ้าของ Booking ตรงกับ Token)</span>
            <StatusBadge status={result.status} />
          </div>
          <div className="mt-1 text-slate-600">
            owner={result.userId} | zone=#{result.zoneId} | qty={result.qty} | version={result.version}
          </div>
        </div>
      )}
    </div>
  );
}
