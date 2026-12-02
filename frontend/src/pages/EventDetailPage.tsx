
import { Link, useParams, useNavigate } from 'react-router-dom';
import { mockEvents } from '../data/mockEvents';
import { isRegistrationOpen } from '../utils/registration';
import { getRemainingSeats, isEventFull } from '../utils/eventUtils';
import Button from '../components/Button';
import './EventDetailPage.css';

export default function EventDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();

  const event = mockEvents.find(
    item =>
      item.id === Number(id) &&
      item.status === 'PUBLISHED'
  );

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
            <Link to="/login">Sign out</Link>
          </nav>
        </div>
      </header>

      <main className="detail-main">
        <Link to="/events" className="detail-back">
          ← Back to Events
        </Link>

        <section className="detail-hero">
          <span className="detail-category">
            {event.category}
          </span>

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

            <div className="detail-info">
              <span>Location</span>
              <strong>{event.location}</strong>
            </div>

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
              disabled={!registrationOpen}
              variant={isFull ? 'secondary' : 'primary'}
              onClick={() => {
                if (!isRegistrationOpen(event, new Date())) {
                  return;
                }

                navigate(
                  isFull
                    ? '/registration/waitlisted'
                    : '/registration/success',
                  { state: { event } }
                );
              }}
            >
              {!registrationOpen
                ? 'Registration Closed'
                : isFull
                  ? 'Join Waiting List'
                  : 'Register Now'}
            </Button>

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
