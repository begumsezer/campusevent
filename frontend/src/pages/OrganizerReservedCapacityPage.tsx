import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  configureReservedCapacity,
  getReservedCapacity,
  listOrganizerEvents,
  type OrganizerEvent,
  type ReservedCapacityResponse,
} from '../api/organizerApi';

function toDateTimeLocal(iso: string | null): string {
  if (!iso) return '';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  return date.toISOString().slice(0, 16);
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
    <main style={{ maxWidth: 640, margin: '2rem auto', padding: '0 1rem' }}>
      <Link to="/organizer/events">← Manage events</Link>
      <h1>Reserved Capacity Configuration</h1>

      <div style={{ marginBottom: '1rem' }}>
        <label htmlFor="event-select">Event</label>
        <select
          id="event-select"
          value={selectedEventId}
          onChange={(e) => setSelectedEventId(e.target.value)}
          style={{ display: 'block', width: '100%', padding: '0.5rem', marginTop: '0.25rem' }}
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
        <section
          aria-label="Current availability breakdown"
          style={{ padding: '0.75rem', border: '1px solid #ccc', borderRadius: 6, marginBottom: '1rem' }}
        >
          <strong>Total Capacity:</strong> {policy.totalCapacity} |{' '}
          <strong>Reserved:</strong> {policy.reservedCapacity} |{' '}
          <strong>General:</strong> {policy.generalCapacity}
        </section>
      )}

      <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '1rem' }}>
        <div>
          <label htmlFor="reserved-group">Eligible Group</label>
          <input
            id="reserved-group"
            type="text"
            placeholder="e.g. CS_CLUB"
            value={reservedGroup}
            onChange={(e) => setReservedGroup(e.target.value)}
            style={{ display: 'block', width: '100%', padding: '0.5rem', marginTop: '0.25rem' }}
          />
        </div>

        <div>
          <label htmlFor="allocation-mode">Allocation Type</label>
          <select
            id="allocation-mode"
            value={mode}
            onChange={(e) => setMode(e.target.value as 'seats' | 'percentage')}
            style={{ display: 'block', width: '100%', padding: '0.5rem', marginTop: '0.25rem' }}
          >
            <option value="seats">Seat Count</option>
            <option value="percentage">Percentage (%)</option>
          </select>
        </div>

        <div>
          <label htmlFor="reserved-amount">
            {mode === 'seats' ? 'Reserved Seats' : 'Reserved Percentage (0–100)'}
          </label>
          <input
            id="reserved-amount"
            type="number"
            min={0}
            max={mode === 'percentage' ? 100 : policy?.totalCapacity}
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            style={{ display: 'block', width: '100%', padding: '0.5rem', marginTop: '0.25rem' }}
          />
        </div>

        <div>
          <label htmlFor="release-time">Release Time (UTC)</label>
          <input
            id="release-time"
            type="datetime-local"
            value={releaseAt}
            onChange={(e) => setReleaseAt(e.target.value)}
            style={{ display: 'block', width: '100%', padding: '0.5rem', marginTop: '0.25rem' }}
          />
        </div>

        {errorMessage && <p role="alert" style={{ color: '#b91c1c' }}>{errorMessage}</p>}
        {statusMessage && <p role="status" style={{ color: '#15803d' }}>{statusMessage}</p>}

        <button type="submit" disabled={saving || !selectedEventId} style={{ padding: '0.6rem 1rem' }}>
          {saving ? 'Saving...' : 'Save Reserved Capacity'}
        </button>
      </form>
    </main>
  );
}