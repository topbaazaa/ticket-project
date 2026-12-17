import { useState, type FormEvent } from 'react';
import { KeyRound, ShieldCheck, User, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { ErrorAlert } from '../common/ErrorAlert';

const PRESET_USERS = [
  { userId: 'user-1', role: 'USER', desc: 'ผู้จองทั่วไป A (ทดสอบจองตั๋ว)' },
  { userId: 'user-2', role: 'USER', desc: 'ผู้จองทั่วไป B (ทดสอบกัน IDOR 403)' },
  { userId: 'organizer-1', role: 'ORGANIZER', desc: 'ผู้จัดงาน (สร้างอีเวนต์/เพิ่มโซน)' },
];

export function AuthModal() {
  const {
    isAuthModalOpen,
    closeAuthModal,
    loginWithDevToken,
    setManualToken,
    isIssuingToken,
    authError,
    session,
  } = useAuth();

  const [customUserId, setCustomUserId] = useState('user-1');
  const [customRole, setCustomRole] = useState('USER');
  const [manualJwt, setManualJwt] = useState('');

  if (!isAuthModalOpen) return null;

  const handleIssueCustom = async (e: FormEvent) => {
    e.preventDefault();
    if (!customUserId.trim()) return;
    await loginWithDevToken(customUserId.trim(), customRole);
  };

  const handleManualSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!manualJwt.trim()) return;
    setManualToken(manualJwt.trim());
    setManualJwt('');
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <ShieldCheck className="h-5 w-5 text-indigo-600" />
            <h2 className="text-lg font-bold text-slate-900">จัดการ JWT Bearer Token (Anti-IDOR)</h2>
          </div>
          <button
            type="button"
            onClick={closeAuthModal}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <p className="mb-4 text-xs text-slate-600">
          ระบบหลังบ้านดึง <code className="rounded bg-slate-100 px-1">currentUserId</code> จาก
          JWT Token ใน Header เสมอ (ไม่รับจาก Body/Query) เลือกจำลอง User ด้านล่างเพื่อออก Token
          จาก <code className="rounded bg-slate-100 px-1">POST /api/v1/auth/dev-token</code>
        </p>

        {authError && (
          <div className="mb-4">
            <ErrorAlert error={authError} />
          </div>
        )}

        <div className="space-y-2">
          <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            สลับผู้ใช้ด่วน (1-Click Dev Token)
          </div>
          <div className="grid gap-2">
            {PRESET_USERS.map((preset) => {
              const active = session?.userId === preset.userId;
              return (
                <button
                  key={preset.userId}
                  type="button"
                  disabled={isIssuingToken}
                  onClick={() => loginWithDevToken(preset.userId, preset.role)}
                  className={`flex items-center justify-between rounded-xl border p-3 text-left transition disabled:opacity-50 ${
                    active
                      ? 'border-indigo-500 bg-indigo-50'
                      : 'border-slate-200 hover:border-indigo-300 hover:bg-slate-50'
                  }`}
                >
                  <div className="flex items-center gap-2.5">
                    <User className="h-4 w-4 text-indigo-600" />
                    <div>
                      <div className="text-sm font-semibold text-slate-900">
                        {preset.userId}{' '}
                        <span className="ml-1 rounded bg-slate-200 px-1.5 py-0.5 text-[10px] font-medium text-slate-700">
                          {preset.role}
                        </span>
                      </div>
                      <div className="text-xs text-slate-500">{preset.desc}</div>
                    </div>
                  </div>
                  <span className="text-xs font-semibold text-indigo-600">
                    {active ? 'ใช้งานอยู่' : 'เลือก'}
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        <form onSubmit={handleIssueCustom} className="mt-5 space-y-2 border-t border-slate-100 pt-4">
          <div className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            กำหนด User ID เอง
          </div>
          <div className="flex gap-2">
            <input
              type="text"
              value={customUserId}
              onChange={(e) => setCustomUserId(e.target.value)}
              placeholder="เช่น user-99"
              className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
            />
            <select
              value={customRole}
              onChange={(e) => setCustomRole(e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-2 text-sm focus:border-indigo-500 focus:outline-none"
            >
              <option value="USER">USER</option>
              <option value="ORGANIZER">ORGANIZER</option>
            </select>
            <button
              type="submit"
              disabled={isIssuingToken}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              ขอ Token
            </button>
          </div>
        </form>

        <form onSubmit={handleManualSubmit} className="mt-4 space-y-2 border-t border-slate-100 pt-4">
          <div className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <KeyRound className="h-3.5 w-3.5" />
            หรือวาง Bearer Token จาก Swagger UI เอง
          </div>
          <div className="flex gap-2">
            <input
              type="text"
              value={manualJwt}
              onChange={(e) => setManualJwt(e.target.value)}
              placeholder="วาง eyJhbGciOi..."
              className="flex-1 rounded-lg border border-slate-300 px-3 py-2 font-mono text-xs focus:border-indigo-500 focus:outline-none"
            />
            <button
              type="submit"
              className="rounded-lg border border-slate-300 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100"
            >
              ใช้ Token นี้
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
