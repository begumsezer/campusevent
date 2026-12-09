import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listStudentNotifications, signOut, type StudentNotification } from '../api/studentApi';
import '../components/EventCard.css';
import './EventListPage.css';

export default function StudentNotificationsPage() {
  const [notifications, setNotifications] = useState<StudentNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    listStudentNotifications(controller.signal)
      .then(data => {
        if (!controller.signal.aborted) setNotifications(data);
      })
      .catch(error => {
        if (!controller.signal.aborted) setError(error.message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, []);

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link to="/events" className="events-logo">campus events.</Link>
          <nav className="events-nav">
            <Link to="/registrations">My Registrations</Link>
            <Link to="/login" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>
      <main className="events-main">
        <h1>Notifications</h1>
        {loading && <p role="status">Loading notifications…</p>}
        {error && <p role="alert">{error} <Link to="/login">Sign in</Link></p>}
        {!loading && !error && (notifications.length ? (
          <section className="events-grid" aria-label="Your notifications">
            {notifications.map(notification => (
              <article className="event-card" key={notification.id}>
                <p>{notification.message}</p>
                <time dateTime={notification.createdAt}>
                  {new Date(notification.createdAt).toLocaleString()}
                </time>
              </article>
            ))}
          </section>
        ) : <p>You have no notifications yet.</p>)}
      </main>
    </div>
  );
}
