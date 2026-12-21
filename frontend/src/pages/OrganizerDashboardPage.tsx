import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';

import Button from '../components/Button';
import Input from '../components/Input';

import { signOut } from '../api/studentApi';

import {
  listDashboardStatistics,
  downloadParticipantsCsv,
  type EventStatistics,
} from '../api/dashboardApi';

import './EventListPage.css';
import './OrganizerDashboardPage.css';

function Metric({
  label,
  value,
}: {
  label: string;
  value: number | string;
}) {
  return (
    <div className="dashboard-metric">
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}

function Rate({
  label,
  value,
}: {
  label: string;
  value: number;
}) {
  return (
    <div className="dashboard-rate">
      <div>
        <span>{label}</span>
        <strong>{value.toFixed(2)}%</strong>
      </div>

      <progress
        aria-label={label}
        value={Math.max(0, Math.min(100, value))}
        max={100}
      />
    </div>
  );
}

function EventStatisticsCard({
  event,
}: {
  event: EventStatistics;
}) {

  const [downloading, setDownloading] = useState(false);
  const [exportError, setExportError] = useState('');

  async function handleExport() {
    setDownloading(true);
    setExportError('');

    try {
      await downloadParticipantsCsv(event.eventId);
    } catch (error) {
      setExportError(
        error instanceof Error
          ? error.message
          : 'Export failed.'
      );
    } finally {
      setDownloading(false);
    }
  }

  return (
    <article className="dashboard-card">

      <div className="dashboard-card-heading">
        <h2>{event.title}</h2>

        <span className="dashboard-status">
          {event.status.replaceAll('_', ' ')}
        </span>
      </div>

      <dl className="dashboard-metrics">

        <Metric
          label="Total capacity"
          value={event.capacity}
        />

        <Metric
          label="Confirmed"
          value={event.confirmedCount}
        />

        <Metric
          label="Occupied seats"
          value={event.occupiedCount}
        />

        <Metric
          label="Remaining seats"
          value={event.remainingSeats}
        />

        <Metric
          label="Waiting list"
          value={event.waitingCount}
        />

        <Metric
          label="Attended"
          value={event.attendedCount}
        />

        <Metric
          label="No-show"
          value={event.noShowCount}
        />

        <Metric
          label="Marked attendance"
          value={event.attendancePopulation}
        />

      </dl>

      <div className="dashboard-rates">

        <Rate
          label="Occupancy rate"
          value={event.occupancyRate}
        />

        <Rate
          label="Attendance rate"
          value={event.attendanceRate}
        />

        <Rate
          label="No-show rate"
          value={event.noShowRate}
        />

      </div>

      <p className="dashboard-note">
        Occupancy is based on confirmed registrations.
        Attendance and no-show rates are based on
        recorded attendance outcomes.
      </p>

      {exportError && (
        <p
          className="dashboard-error"
          role="alert"
        >
          {exportError}
        </p>
      )}

      <Button
        fullWidth
        disabled={downloading}
        onClick={handleExport}
      >
        {downloading
          ? 'Downloading…'
          : 'Download participants CSV'}
      </Button>

    </article>
  );
}

export default function OrganizerDashboardPage() {

  const [events, setEvents] = useState<EventStatistics[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);

  useEffect(() => {

    const controller = new AbortController();

    listDashboardStatistics(controller.signal)

      .then(data => {
        if (!controller.signal.aborted) {
          setEvents(data);
        }
      })

      .catch((failure: unknown) => {
        if (!controller.signal.aborted) {
          setEvents([]);

          setError(
            failure instanceof Error
              ? failure.message
              : 'Unable to load statistics.'
          );
        }
      })

      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });

    return () => controller.abort();

  }, [revision]);

  function refresh() {
    setLoading(true);
    setError('');
    setRevision(value => value + 1);
  }

  const filtered = events.filter(event =>
    event.title
      .toLowerCase()
      .includes(search.trim().toLowerCase())
  );

  return (

    <div className="events-page">

      <header className="events-header">

        <div className="events-navbar">

          <Link
            to="/organizer/dashboard"
            className="events-logo"
          >
            campus events.
          </Link>

          <nav className="events-nav">
            <Link to="/organizer/events">Manage events</Link>

            <Link
              to="/organizer/dashboard"
              className="nav-active"
              aria-current="page"
            >
              Dashboard
            </Link>

            <Link to="/organizer/reserved-capacity">
              Reserved Capacity
            </Link>

            <Link
              to="/login?portal=organizer"
              onClick={signOut}
            >
              Sign out
            </Link>

          </nav>

        </div>

      </header>

      <main className="events-main">

        <section className="events-hero">

          <h1>Organizer Dashboard</h1>

          <p>
            View registration and attendance statistics
            and export participant lists.
          </p>

        </section>

        <section className="dashboard-filters">

          <div className="events-search">

            <Input
              label="Search events"
              type="search"
              placeholder="Search by event name..."
              value={search}
              onChange={event =>
                setSearch(event.target.value)
              }
            />

          </div>

          <Button
            variant="outline"
            onClick={refresh}
            disabled={loading}
          >
            Refresh
          </Button>

        </section>

        {loading && (
          <p role="status">
            Loading event statistics…
          </p>
        )}

        {!loading && error && (

          <div className="events-empty">

            <p
              role="alert"
              className="dashboard-error"
            >
              {error}
            </p>

            <Link
              to="/login?portal=organizer"
              onClick={signOut}
              className="dashboard-login-link"
            >
              Return to organizer sign in
            </Link>

          </div>

        )}

        {!loading && !error && (

          <>

            <p className="events-count">
              {filtered.length} events found
            </p>

            {filtered.length > 0 ? (

              <section
                className="dashboard-grid"
                aria-label="Event statistics"
              >

                {filtered.map(event => (

                  <EventStatisticsCard
                    key={event.eventId}
                    event={event}
                  />

                ))}

              </section>

            ) : (

              <div className="events-empty">

                <h2>
                  {events.length === 0
                    ? 'No organizer events found'
                    : 'No matching events'}
                </h2>

                <p>
                  {events.length === 0
                    ? 'Statistics will appear when you have events.'
                    : 'Try a different event name.'}
                </p>

              </div>

            )}

          </>

        )}

      </main>

    </div>

  );
}
