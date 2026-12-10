import { signOut } from '../api/studentApi';

import { useState } from 'react';
import { Link } from 'react-router-dom';
import EventCard from '../components/EventCard';
import Input from '../components/Input';
import { useStudentEvents } from '../api/useStudentEvents';
import { getUpcomingEvents } from '../utils/eventUtils';
import './EventListPage.css';

export default function EventListPage() {
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('All');

  const { events, error, loading } = useStudentEvents();
  const upcomingEvents = getUpcomingEvents(events, new Date());

  const categories = [
    'All',
    ...new Set(upcomingEvents.flatMap(event => event.category ? [event.category] : []))
  ];

  const filteredEvents = upcomingEvents
    .filter(event =>
      event.title.toLowerCase().includes(search.toLowerCase()) &&
      (category === 'All' || event.category === category)
    )
    .sort((a, b) =>
      new Date(a.startDate).getTime() -
      new Date(b.startDate).getTime()
    );

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link to="/events" className="events-logo">
            campus events.
          </Link>

          <nav className="events-nav">
            <Link to="/events" className="nav-active">
              Events
            </Link>

            <Link to="/registrations">My Registrations</Link>
            <Link to="/login" onClick={signOut}>
              Sign out
            </Link>
          </nav>
        </div>
      </header>

      <main className="events-main">
        <section className="events-hero">
          <span className="events-tag">
            DISCOVER YOUR CAMPUS
          </span>

          <h1>Upcoming Events</h1>

          <p>
            Explore, connect and be part of your campus community.
          </p>
        </section>

        <section className="events-filters">
          <div className="events-search">
            <Input
              label="Search events"
              type="search"
              placeholder="Search by event name..."
              value={search}
              onChange={event => setSearch(event.target.value)}
            />
          </div>

          {categories.length > 1 && <div className="category-filter">
            <label htmlFor="category">Category</label>

            <select
              id="category"
              value={category}
              onChange={event => setCategory(event.target.value)}
            >
              {categories.map(item => (
                <option key={item} value={item}>
                  {item === 'All' ? 'All categories' : item}
                </option>
              ))}
            </select>
          </div>}
        </section>

        {!loading && !error && <p className="events-count">
          {filteredEvents.length} events found
        </p>}

        {loading && <p role="status">Loading events…</p>}
        {error && <p role="alert">{error}</p>}
        {!loading && !error && (filteredEvents.length > 0 ? (
          <section className="events-grid">
            {filteredEvents.map(event => (
              <EventCard key={event.id} event={event} />
            ))}
          </section>
        ) : (
          <div className="events-empty">
            <h2>No events found</h2>
            <p>Try a different search or category.</p>
          </div>
        ))}
      </main>
    </div>
  );
}
