import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  configureReservedCapacity,
  getReservedCapacity,
  listOrganizerEvents,
  type OrganizerEvent,
  type ReservedCapacityResponse,
} from '../api/organizerApi';
import { signOut } from '../api/studentApi';
import Button from '../components/Button';
import Input from '../components/Input';
import './EventListPage.css';
import './OrganizerDashboardPage.css';
import './OrganizerEventsPage.css';

function toDateTimeLocal(iso: string | null): string {
  if (!iso) return '';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  // datetime-local fields have no zone, so shift to the browser's zone before cutting the ISO string.
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

export default function OrganizerReservedCapacityPage() {
  const { id } = useParams();
  const [events, setEvents] = useState<OrganizerEvent[]>([]);
  const [selectedEventId, setSelectedEventId] = useState<string>(id ?? '');
  const [policy, setPolicy] = useState<ReservedCapacityResponse | null>(null);

  const [reservedGroup, setReservedGroup] = useState('');
  const [mode, setMode] = useState<'seats' | 'percentage'>('seats');
  const [amount, setAmount] = useState('0');
  const [releaseAt, setReleaseAt] = useState('');

  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

 useEffect(() => {
    const controller = new AbortController();
    listOrganizerEvents(controller.signal)
      .then((list) => {
        setEvents(list);
        if (list.length > 0) {
          setSelectedEventId((prev) => prev || String(list[0].id));
        }
      })
      .catch((err) => {
        if (err.name !== 'AbortError') setErrorMessage(err.message);
      });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (!selectedEventId) return;
    const eventId = Number(selectedEventId);
    if (Number.isNaN(eventId)) return;

    const controller = new AbortController();
    getReservedCapacity(eventId, controller.signal)
      .then((data) => {
        setErrorMessage(null);
        setPolicy(data);
        setReservedGroup(data.reservedGroup ?? '');
        setMode('seats');
        setAmount(String(data.reservedCapacity));
        setReleaseAt(toDateTimeLocal(data.reservationReleaseAt));
      })
      .catch((err) => {
        if (err.name !== 'AbortError') setErrorMessage(err.message);
      });
    return () => controller.abort();
  }, [selectedEventId]);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedEventId) return;

    setSaving(true);
    setErrorMessage(null);
    setStatusMessage(null);

    const numericValue = Number(amount);
    if (Number.isNaN(numericValue) || numericValue < 0) {
      setErrorMessage('Reserved capacity must be a non-negative number.');
      setSaving(false);
      return;
    }

    const isoRelease = releaseAt ? new Date(releaseAt).toISOString() : null;

    try {
      const updated = await configureReservedCapacity(Number(selectedEventId), {
        reservedGroup: reservedGroup.trim() || null,
        reservedSeats: mode === 'seats' ? numericValue : null,
        reservedPercentage: mode === 'percentage' ? numericValue : null,
        reservationReleaseAt: isoRelease,
      });
      setPolicy(updated);
      setStatusMessage(
        `Saved: ${updated.reservedCapacity} reserved / ${updated.generalCapacity} general seats (Total: ${updated.totalCapacity}).`,
      );
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : 'Failed to update reserved capacity.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link className="events-logo" to="/organizer/events">campus events.</Link>
          <nav className="events-nav organizer-nav">
            <Link to="/organizer/events">Manage events</Link>
            <Link to="/organizer/dashboard">Dashboard</Link>
            <Link className="nav-active" aria-current="page" to="/organizer/reserved-capacity">Reserved capacity</Link>
            <Link to="/login?portal=organizer" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>

      <main className="events-main">
        <section className="events-hero organizer-hero">
          <div>
            <h1>Reserved Capacity Configuration</h1>
            <p>Hold part of an event's seats for one student group until the release time.</p>
          </div>
        </section>

        <form className="dashboard-card organizer-form" onSubmit={handleSubmit}>
          <div className="input-group">
            <label className="input-label" htmlFor="event-select">Event</label>
            <select
              id="event-select"
              className="input-field"
              value={selectedEventId}
              onChange={(e) => {
                setSelectedEventId(e.target.value);
                setStatusMessage(null);
              }}
            >
              {events.length === 0 && <option value="">No organizer events found</option>}
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>
                  #{ev.id} — {ev.title} (Capacity: {ev.capacity})
                </option>
              ))}
            </select>
          </div>

          {policy && (
            <section aria-label="Current availability breakdown">
              <strong>Total Capacity:</strong> {policy.totalCapacity} |{' '}
              <strong>Reserved:</strong> {policy.reservedCapacity} |{' '}
              <strong>General:</strong> {policy.generalCapacity}
            </section>
          )}

          <Input
            id="reserved-group"
            label="Eligible Group"
            type="text"
            placeholder="e.g. CS_CLUB"
            value={reservedGroup}
            onChange={(e) => setReservedGroup(e.target.value)}
          />

          <div className="input-group">
            <label className="input-label" htmlFor="allocation-mode">Allocation Type</label>
            <select
              id="allocation-mode"
              className="input-field"
              value={mode}
              onChange={(e) => setMode(e.target.value as 'seats' | 'percentage')}
            >
              <option value="seats">Seat Count</option>
              <option value="percentage">Percentage (%)</option>
            </select>
          </div>

          <Input
            id="reserved-amount"
            label={mode === 'seats' ? 'Reserved Seats' : 'Reserved Percentage (0–100)'}
            type="number"
            min={0}
            max={mode === 'percentage' ? 100 : policy?.totalCapacity}
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />

          <Input
            id="release-time"
            label="Release Time (your local time)"
            type="datetime-local"
            value={releaseAt}
            onChange={(e) => setReleaseAt(e.target.value)}
          />

          {errorMessage && <p role="alert" className="dashboard-error">{errorMessage}</p>}
          {statusMessage && <p role="status">{statusMessage}</p>}

          <Button type="submit" disabled={saving || !selectedEventId}>
            {saving ? 'Saving...' : 'Save Reserved Capacity'}
          </Button>
        </form>
      </main>
    </div>
  );
}
