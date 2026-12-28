import { signOut } from '../api/studentApi';

import { Link, useLocation, useNavigate } from 'react-router-dom';
import type { Event } from '../types/Event';
import Button from '../components/Button';
import './ConfirmationPage.css';

export default function WaitingListPage() {
  const location = useLocation();
  const navigate = useNavigate();

  const event = location.state?.event as Event | undefined;

  return (
    <div className="confirmation-page">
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

      <main className="confirmation-main">
        <section className="confirmation-card">
          {event ? (
            <>
              <div className="confirmation-icon waiting">
                ◷
              </div>

              <h1>You're on the Waiting List!</h1>

              <p className="confirmation-description">
                {event.remainingSeats
                  ? 'The remaining seats are reserved for a student group.'
                  : 'This event is currently full.'}
                {' '}You have been added to the waiting list.
              </p>

              <div className="confirmation-event">
                <h3>{event.title}</h3>

                <p>
                  {new Date(event.startDate).toLocaleDateString(
                    'en-US',
                    {
                      month: 'long',
                      day: 'numeric',
                      year: 'numeric'
                    }
                  )}
                </p>

                {event.location && <p>{event.location}</p>}
              </div>

            </>
          ) : (
            <>
              <h1>No waiting list entry found</h1>

              <p className="confirmation-description">
                Please select an event first.
              </p>
            </>
          )}

          <Button
            fullWidth
            onClick={() => navigate('/events')}
          >
            Back to Events
          </Button>
        </section>
      </main>
    </div>
  );
}
