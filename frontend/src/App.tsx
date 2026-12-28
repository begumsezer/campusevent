
import {
  BrowserRouter,
  Routes,
  Route,
  Navigate
} from 'react-router-dom';

import LoginPage from './pages/LoginPage';
import OrganizerEventsPage from './pages/OrganizerEventsPage';
import OrganizerDashboardPage from './pages/OrganizerDashboardPage';
import EventListPage from './pages/EventListPage';
import EventDetailPage from './pages/EventDetailPage';
import RegistrationSuccessPage from './pages/RegistrationSuccessPage';
import WaitingListPage from './pages/WaitingListPage';
import StudentRegistrationsPage from './pages/StudentRegistrationsPage';
import StudentNotificationsPage from './pages/StudentNotificationsPage';
import OrganizerReservedCapacityPage from './pages/OrganizerReservedCapacityPage';
import AdminDashboardPage from './pages/AdminDashboardPage';
function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<Navigate to="/login" replace />} />

        <Route path="/login" element={<LoginPage />} />

        <Route path="/organizer/events" element={<OrganizerEventsPage />} />
        <Route path="/organizer/dashboard" element={<OrganizerDashboardPage />} />

        <Route path="/events" element={<EventListPage />} />

        <Route path="/events/:id" element={<EventDetailPage />} />
        <Route path="/registrations" element={<StudentRegistrationsPage />} />
        <Route path="/notifications" element={<StudentNotificationsPage />} />

        <Route
          path="/registration/success"
          element={<RegistrationSuccessPage />}
        />

        <Route
          path="/registration/waitlisted"
          element={<WaitingListPage />}
        />
        <Route
          path="/organizer/reserved-capacity"
          element={<OrganizerReservedCapacityPage />}
        />

        <Route
          path="/organizer/events/:id/reserved-capacity"
          element={<OrganizerReservedCapacityPage />}
        />
        <Route path="/admin" element={<AdminDashboardPage />} />
        <Route path="*" element={<h1>Page not found</h1>} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
