import { signOut } from '../api/studentApi';

import { Link, useParams, useNavigate } from 'react-router-dom';
import { useState } from 'react';
import { registerForEvent } from '../api/studentApi';
import { useStudentEvents } from '../api/useStudentEvents';
import { isRegistrationOpen } from '../utils/registration';
import { getRemainingSeats, isEventFull } from '../utils/eventUtils';
import Button from '../components/Button';
import './EventDetailPage.css';

export default function EventDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();

  const { events, error, loading } = useStudentEvents();
  const [registrationError, setRegistrationError] = useState('');
  const [pending, setPending] = useState(false);
  const event = events.find(
    item =>
      item.id === Number(id) &&
      item.status === 'PUBLISHED'
  );

  if (loading || error) {
    return (
      <main className="detail-not-found">
        {loading ? <p role="status">Loading event…</p> : <p role="alert">{error}</p>}
        <Link to="/events">Back to Events</Link>
        {error && <Link to="/login">Sign in</Link>}
      </main>
    );
  }

  if (!event) {
    return (
      <main className="detail-not-found">
        <h1>Event not found</h1>
        <p>This event is not available.</p>

        <Button onClick={() => navigate('/events')}>
          Back to Events
        </Button>
      </main>
    );
  }

  const remainingSeats = getRemainingSeats(event);
  const isFull = isEventFull(event);

  const registrationOpen = isRegistrationOpen(
    event,
    new Date()
  );

  const occupancy = event.capacity > 0
    ? Math.min(
        100,
        (event.registeredCount / event.capacity) * 100
      )
    : 100;

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString('en-US', {
      month: 'long',
      day: 'numeric',
      year: 'numeric'
    });

  const formatTime = (date: string) =>
    new Date(date).toLocaleTimeString('en-GB', {
      hour: '2-digit',
      minute: '2-digit'
    });

  return (
    <div className="detail-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link to="/events" className="events-logo">
            campus events.
          </Link>

          <nav className="events-nav">
            <Link to="/events">Events</Link>
            <Link to="/login" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>

      <main className="detail-main">
        <Link to="/events" className="detail-back">
          ← Back to Events
        </Link>

        <section className="detail-hero">
          {event.category && <span className="detail-category">{event.category}</span>}

          <h1>{event.title}</h1>
          <p>{event.description}</p>
        </section>

        <div className="detail-grid">
          <section className="detail-panel">
            <h2>Event Information</h2>

            <div className="detail-info">
              <span>Date</span>
              <strong>
                {formatDate(event.startDate)}
              </strong>
            </div>

            <div className="detail-info">
              <span>Time</span>
              <strong>
                {formatTime(event.startDate)} – {formatTime(event.endDate)}
              </strong>
            </div>

            {event.location && <div className="detail-info">
              <span>Location</span>
              <strong>{event.location}</strong>
            </div>}

            <div className="detail-info">
              <span>Registration deadline</span>
              <strong>
                {formatDate(event.registrationDeadline)}
              </strong>
            </div>
          </section>

          <section className="detail-panel">
            <h2>Registration</h2>

            <span
              className={`seat-status ${isFull ? 'full' : 'available'}`}
            >
              {isFull
                ? 'Event full'
                : `${remainingSeats} seats available`}
            </span>

            <div className="detail-registered">
              {event.registeredCount} / {event.capacity}
            </div>

            <p className="detail-muted">
              Students registered
            </p>

            <div className="capacity-bar">
              <div
                className={`capacity-fill ${isFull ? 'full' : ''}`}
                style={{ width: `${occupancy}%` }}
              />
            </div>

            <Button
              fullWidth
              disabled={!registrationOpen || pending}
              variant={isFull ? 'secondary' : 'primary'}
              onClick={async () => {
                if (pending || !isRegistrationOpen(event, new Date())) return;
                setPending(true);
                setRegistrationError('');
                try {
                  const result = await registerForEvent(event.id);
                  navigate(result.status === 'WAITLISTED'
                    ? '/registration/waitlisted'
                    : '/registration/success', { state: { event } });
                } catch (error) {
                  setRegistrationError(error instanceof Error ? error.message : 'Registration failed.');
                } finally {
                  setPending(false);
                }
              }}
            >
              {pending ? 'Submitting…' : !registrationOpen
                ? 'Registration Closed'
                : isFull
                  ? 'Join Waiting List'
                  : 'Register Now'}
            </Button>
            {registrationError && <p role="alert">{registrationError}</p>}

            <p className="detail-muted">
              {!registrationOpen
                ? 'Registration is no longer available for this event.'
                : isFull
                  ? 'Join the waiting list for an available seat.'
                  : 'Reserve your place at this event.'}
            </p>
          </section>
        </div>
      </main>
    </div>
  );
}
