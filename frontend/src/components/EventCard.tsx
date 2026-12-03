
import { useNavigate } from 'react-router-dom';
import type { Event } from '../types/Event';
import { getRemainingSeats, isEventFull } from '../utils/eventUtils';
import Button from './Button';
import './EventCard.css';

interface EventCardProps {
  event: Event;
}

export default function EventCard({ event }: EventCardProps) {
  const navigate = useNavigate();

  const remainingSeats = getRemainingSeats(event);
  const isFull = isEventFull(event);

  const occupancy = event.capacity > 0
    ? Math.min(100, (event.registeredCount / event.capacity) * 100)
    : 100;

  const formattedDate = new Date(event.startDate)
    .toLocaleDateString('en-US', {
      month: 'long',
      day: 'numeric',
      year: 'numeric'
    });

  return (
    <article className="event-card">
      {event.category && <span className="event-category">{event.category}</span>}

      <h3>{event.title}</h3>

      <p className="event-card-description">
        {event.description}
      </p>

      <div className="event-info">
        <p>{formattedDate}</p>
        {event.location && <p>{event.location}</p>}
      </div>

      <div className="event-capacity">
        <span className={`seat-status ${isFull ? 'full' : 'available'}`}>
          {isFull
            ? 'Event full'
            : `${remainingSeats} seats available`}
        </span>

        <div className="capacity-bar">
          <div
            className={`capacity-fill ${isFull ? 'full' : ''}`}
            style={{ width: `${occupancy}%` }}
          />
        </div>

        <p className="capacity-text">
          {event.registeredCount} / {event.capacity} registered
        </p>
      </div>

      <Button
        fullWidth
        onClick={() => navigate(`/events/${event.id}`)}
      >
        View Details
      </Button>
    </article>
  );
}
