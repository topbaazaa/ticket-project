import { useState, type FormEvent } from 'react';
import { Plus, X } from 'lucide-react';
import type { CreateEventRequest } from '../../types/event';
import type { NormalizedApiError } from '../../types/apiError';
import { normalizeApiError } from '../../services/http/errorNormalizer';
import { ErrorAlert } from '../common/ErrorAlert';

interface CreateEventModalProps {
  isOpen: boolean;
  onClose: () => void;
  onCreate: (payload: CreateEventRequest) => Promise<unknown>;
}

export function CreateEventModal({ isOpen, onClose, onCreate }: CreateEventModalProps) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [venue, setVenue] = useState('');
  const [eventDate, setEventDate] = useState('2027-03-15T19:00');
  const [zoneName, setZoneName] = useState('VIP Standing');
  const [price, setPrice] = useState('2900');
  const [capacity, setCapacity] = useState('100');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<NormalizedApiError | null>(null);

  if (!isOpen) return null;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setIsSubmitting(true);
    setError(null);
    try {
      const isoDate = new Date(eventDate).toISOString();
      await onCreate({
        title,
        description: description || undefined,
        venue,
        eventDate: isoDate,
        zones: [
          {
            zoneName,
            price: Number(price),
            capacity: Number(capacity),
          },
        ],
      });
      setTitle('');
      setDescription('');
      setVenue('');
      onClose();
    } catch (err) {
      setError(normalizeApiError(err));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-lg font-bold text-slate-900">สร้างงานอีเวนต์ใหม่ (event-service)</h2>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && (
          <div className="mb-4">
            <ErrorAlert error={error} onDismiss={() => setError(null)} />
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-700">ชื่องานอีเวนต์ *</label>
            <input
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="เช่น Bangkok Jazz Night 2027"
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-700">รายละเอียด</label>
            <textarea
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="รายละเอียดงานอีเวนต์..."
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
            />
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">สถานที่จัดงาน *</label>
              <input
                required
                value={venue}
                onChange={(e) => setVenue(e.target.value)}
                placeholder="Impact Arena"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">วันและเวลาจัดงาน *</label>
              <input
                required
                type="datetime-local"
                value={eventDate}
                onChange={(e) => setEventDate(e.target.value)}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
              />
            </div>
          </div>

          <div className="rounded-xl bg-slate-50 p-3">
            <div className="mb-2 text-xs font-semibold text-slate-700">โซนที่นั่งเริ่มต้น</div>
            <div className="grid grid-cols-3 gap-2">
              <input
                required
                value={zoneName}
                onChange={(e) => setZoneName(e.target.value)}
                placeholder="ชื่อโซน"
                className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
              />
              <input
                required
                type="number"
                min={0}
                value={price}
                onChange={(e) => setPrice(e.target.value)}
                placeholder="ราคา"
                className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
              />
              <input
                required
                type="number"
                min={1}
                value={capacity}
                onChange={(e) => setCapacity(e.target.value)}
                placeholder="จำนวนที่นั่ง"
                className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
              />
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              ยกเลิก
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              <Plus className="h-4 w-4" />
              {isSubmitting ? 'กำลังบันทึก...' : 'สร้างงานอีเวนต์'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
