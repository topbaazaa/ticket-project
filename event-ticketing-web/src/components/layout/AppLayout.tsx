import type { ReactNode } from 'react';
import { Navbar } from './Navbar';
import { RequestTraceBar } from './RequestTraceBar';
import { AuthModal } from '../auth/AuthModal';

export function AppLayout({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-screen bg-slate-50 pb-14">
      <Navbar />
      <main className="mx-auto max-w-6xl px-4 py-6">{children}</main>
      <RequestTraceBar />
      <AuthModal />
    </div>
  );
}
