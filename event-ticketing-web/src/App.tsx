import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { TraceProvider } from './context/TraceContext';
import { AppLayout } from './components/layout/AppLayout';
import { EventsPage } from './pages/EventsPage';
import { EventDetailPage } from './pages/EventDetailPage';
import { MyBookingsPage } from './pages/MyBookingsPage';
import { SystemStatusPage } from './pages/SystemStatusPage';

export function App() {
  return (
    <TraceProvider>
      <AuthProvider>
        <BrowserRouter>
          <AppLayout>
            <Routes>
              <Route path="/" element={<EventsPage />} />
              <Route path="/events/:eventId" element={<EventDetailPage />} />
              <Route path="/my-bookings" element={<MyBookingsPage />} />
              <Route path="/system-status" element={<SystemStatusPage />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </AppLayout>
        </BrowserRouter>
      </AuthProvider>
    </TraceProvider>
  );
}

export default App;
