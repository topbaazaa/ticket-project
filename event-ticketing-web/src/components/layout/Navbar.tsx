import { NavLink } from 'react-router-dom';
import { Activity, Calendar, KeyRound, LogOut, Ticket, UserCheck } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';

export function Navbar() {
  const { session, isAuthenticated, openAuthModal, logout } = useAuth();

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition ${
      isActive
        ? 'bg-indigo-600 text-white shadow-xs'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
        <div className="flex items-center gap-6">
          <NavLink to="/" className="flex items-center gap-2 font-bold text-slate-900">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-xs">
              <Ticket className="h-5 w-5" />
            </span>
            <div className="leading-tight">
              <div className="text-sm font-bold">Event Ticketing</div>
              <div className="text-[11px] font-medium text-slate-500">React 19 + Microservices</div>
            </div>
          </NavLink>

          <nav className="flex items-center gap-1">
            <NavLink to="/" end className={navLinkClass}>
              <Calendar className="h-4 w-4" />
              งานอีเวนต์
            </NavLink>
            <NavLink to="/my-bookings" className={navLinkClass}>
              <Ticket className="h-4 w-4" />
              การจองของฉัน
            </NavLink>
            <NavLink to="/system-status" className={navLinkClass}>
              <Activity className="h-4 w-4" />
              สถานะระบบ
            </NavLink>
          </nav>
        </div>

        <div className="flex items-center gap-2">
          {isAuthenticated && session ? (
            <>
              <button
                type="button"
                onClick={openAuthModal}
                className="inline-flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100"
                title="คลิกเพื่อสลับ User / JWT Token"
              >
                <UserCheck className="h-4 w-4 text-emerald-600" />
                <span>{session.userId}</span>
                <span className="rounded bg-emerald-200/70 px-1.5 py-0.5 text-[10px]">
                  {session.role}
                </span>
              </button>
              <button
                type="button"
                onClick={logout}
                className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900"
                title="ออกจากระบบ (ล้าง Token)"
              >
                <LogOut className="h-3.5 w-3.5" />
                ออก
              </button>
            </>
          ) : (
            <button
              type="button"
              onClick={openAuthModal}
              className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-slate-800"
            >
              <KeyRound className="h-3.5 w-3.5" />
              เข้าสู่ระบบ / ขอ JWT Token
            </button>
          )}
        </div>
      </div>
    </header>
  );
}
