import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listStudentRegistrations, signOut, type StudentRegistration } from '../api/studentApi';
import './EventListPage.css';
import '../components/EventCard.css';

export default function StudentRegistrationsPage() {
  const [registrations, setRegistrations] = useState<StudentRegistration[]>([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listStudentRegistrations(controller.signal)
      .then(data => {
        if (!controller.signal.aborted) setRegistrations(data);
      })
      .catch(error => {
        if (!controller.signal.aborted) setError(error.message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [attempt]);

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link to="/events" className="events-logo">campus events.</Link>
          <nav className="events-nav">
            <Link to="/events">Events</Link>
            <Link to="/login" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>
      <main className="events-main">
        <h1>My Registrations</h1>
        {loading && <p role="status">Loading registrations…</p>}
        {error && (
          <div>
            <p role="alert">{error}</p>
            <button type="button" onClick={() => {
              setError('');
              setLoading(true);
              setAttempt(attempt + 1);
            }}>Try again</button>
            {' '}<Link to="/login">Sign in</Link>
          </div>
        )}
        {!loading && !error && (registrations.length ? (
          <section className="events-grid" aria-label="Your registrations">
            {registrations.map(registration => (
              <article className="event-card" key={registration.id}>
                <h2>{registration.eventTitle ?? `Event #${registration.eventId}`}</h2>
                {registration.startsAt && (
                  <time dateTime={registration.startsAt}>
                    {new Date(registration.startsAt).toLocaleDateString()}
                  </time>
                )}
                <p>Status: <strong>{registration.status.replaceAll('_', ' ')}</strong></p>
                {registration.status === 'WAITLISTED' && registration.waitlistPosition !== null && (
                  <p>Waiting-list position: <strong>#{registration.waitlistPosition}</strong></p>
                )}
              </article>
            ))}
          </section>
        ) : <p>You have no registrations yet. <Link to="/events">Browse events</Link></p>)}
      </main>
    </div>
  );
}
