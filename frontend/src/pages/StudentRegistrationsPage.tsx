import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { cancelRegistration, listStudentRegistrations, signOut, withdrawFromWaitlist, type StudentRegistration } from '../api/studentApi';
import Button from '../components/Button';
import './EventListPage.css';
import '../components/EventCard.css';

export default function StudentRegistrationsPage() {
  const [registrations, setRegistrations] = useState<StudentRegistration[]>([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);

  const [changing, setChanging] = useState<number | null>(null);
  const [actionError, setActionError] = useState('');

  async function cancel(registration: StudentRegistration) {
    setChanging(registration.id);
    setActionError('');
    try {
      if (registration.canWithdraw) {
        await withdrawFromWaitlist(registration.id);
      } else {
        await cancelRegistration(registration.id);
      }
      setLoading(true);
      setAttempt(count => count + 1);
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Could not update this registration.');
    } finally {
      setChanging(null);
    }
  }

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
            <Link to="/notifications">Notifications</Link>
            <Link to="/login" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>
      <main className="events-main">
        <h1>My Registrations</h1>
        {actionError && <p role="alert">{actionError}</p>}
        {loading && <p role="status">Loading registrations…</p>}
        {error && (
          <div>
            <p role="alert">{error}</p>
            <Button variant="secondary" onClick={() => {
              setError('');
              setLoading(true);
              setAttempt(attempt + 1);
            }}>Try again</Button>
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
                {(registration.canWithdraw || registration.canCancel) && (
                  <Button variant="secondary" fullWidth disabled={changing !== null} onClick={() => void cancel(registration)}>
                    {changing === registration.id
                      ? 'Updating…'
                      : registration.canWithdraw ? 'Leave waiting list' : 'Cancel registration'}
                  </Button>
                )}
              </article>
            ))}
          </section>
        ) : <p>You have no registrations yet. <Link to="/events">Browse events</Link></p>)}
      </main>
    </div>
  );
}
