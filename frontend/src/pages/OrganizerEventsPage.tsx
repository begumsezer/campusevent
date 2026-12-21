import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import Button from '../components/Button';
import Input from '../components/Input';
import { signOut } from '../api/studentApi';
import {
  cancelOrganizerEvent, listOrganizerEvents, publishOrganizerEvent, saveOrganizerEvent,
  type EventDraft, type OrganizerEvent,
} from '../api/organizerApi';
import './EventListPage.css';
import './OrganizerDashboardPage.css';
import './OrganizerEventsPage.css';

const dateFields = [
  ['registrationOpensAt', 'Registration opens'],
  ['registrationClosesAt', 'Registration closes'],
  ['startsAt', 'Event starts'],
  ['endsAt', 'Event ends'],
  ['cancellationDeadline', 'Cancellation deadline'],
] as const;

function localDate(value: string) {
  const date = new Date(value);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

function EventForm({ event, pending, onSave, onClose }: {
  event: OrganizerEvent | null;
  pending: boolean;
  onSave: (draft: EventDraft) => void;
  onClose: () => void;
}) {
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const values = new FormData(e.currentTarget);
    const date = (name: string) => new Date(String(values.get(name))).toISOString();
    onSave({
      title: String(values.get('title')).trim(),
      description: String(values.get('description')).trim(),
      capacity: Number(values.get('capacity')),
      registrationOpensAt: date('registrationOpensAt'),
      registrationClosesAt: date('registrationClosesAt'),
      startsAt: date('startsAt'),
      endsAt: date('endsAt'),
      cancellationDeadline: date('cancellationDeadline'),
    });
  }

  return (
    <form className="dashboard-card organizer-form" onSubmit={submit}>
      <h2>{event ? 'Edit draft' : 'Create an event'}</h2>
      <Input name="title" label="Event title" required maxLength={255} defaultValue={event?.title} />
      <label className="input-group">
        <span className="input-label">Description</span>
        <textarea className="input-field" name="description" rows={4} defaultValue={event?.description ?? ''} />
      </label>
      <Input name="capacity" label="Total seats" type="number" min={1} max={5000} required defaultValue={event?.capacity ?? 50} />
      <div className="organizer-dates">
        {dateFields.map(([key, label]) => (
          <Input key={key} label={label} name={key} type="datetime-local" required
            defaultValue={event ? localDate(event[key]) : undefined} />
        ))}
      </div>
      <p className="dashboard-note">Dates use your local time. Draft events are visible to organizers only until published.</p>
      <div className="organizer-actions">
        <Button type="submit" disabled={pending}>{pending ? 'Saving…' : 'Save draft'}</Button>
        <Button variant="outline" onClick={onClose} disabled={pending}>Close</Button>
      </div>
    </form>
  );
}

export default function OrganizerEventsPage() {
  const [events, setEvents] = useState<OrganizerEvent[]>([]);
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  const [editing, setEditing] = useState<OrganizerEvent | null | undefined>();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    listOrganizerEvents(controller.signal)
      .then(data => { if (!controller.signal.aborted) setEvents(data); })
      .catch((failure: unknown) => {
        if (!controller.signal.aborted) setError(failure instanceof Error ? failure.message : 'Unable to load events.');
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [revision]);

  async function mutate(action: () => Promise<unknown>, message: string) {
    if (pending) return;
    setPending(true);
    setError('');
    setNotice('');
    try {
      await action();
      setEditing(undefined);
      setNotice(message);
      setLoading(true);
      setRevision(value => value + 1);
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Unable to save the event.');
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link className="events-logo" to="/organizer/events">campus events.</Link>
          <nav className="events-nav organizer-nav">
            <Link className="nav-active" aria-current="page" to="/organizer/events">Manage events</Link>
            <Link to="/organizer/dashboard">Dashboard</Link>
            <Link to="/organizer/reserved-capacity">Reserved capacity</Link>
            <Link to="/login?portal=organizer" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>
      <main className="events-main">
        <section className="events-hero organizer-hero">
          <div><h1>Manage your events</h1><p>Create and publish campus events for students.</p></div>
          <Button variant="secondary" disabled={pending || loading} onClick={() => { setEditing(null); setError(''); setNotice(''); }}>+ Create event</Button>
        </section>
        {error && <p className="organizer-feedback dashboard-error" role="alert">{error}</p>}
        {notice && <p className="organizer-feedback" role="status">{notice}</p>}
        {editing !== undefined && (
          <EventForm key={editing?.id ?? 'new'} event={editing} pending={pending}
            onClose={() => setEditing(undefined)}
            onSave={draft => void mutate(() => saveOrganizerEvent(draft, editing?.id), 'Draft saved successfully.')} />
        )}
        <h2 className="organizer-section-title">Your events</h2>
        {loading ? <p role="status">Loading events…</p> : events.length === 0 ? (
          <div className="events-empty"><h2>No events yet</h2><p>Create your first event to get started.</p></div>
        ) : (
          <section className="dashboard-grid" aria-label="Your events">
            {events.map(event => (
              <article className="dashboard-card" key={event.id}>
                <div className="dashboard-card-heading">
                  <h2>{event.title}</h2>
                  <span className="dashboard-status">{event.status.replaceAll('_', ' ')}</span>
                </div>
                {event.description && <p>{event.description}</p>}
                <dl className="organizer-details">
                  <div><dt>Starts</dt><dd>{new Date(event.startsAt).toLocaleString()}</dd></div>
                  <div><dt>Total capacity</dt><dd>{event.capacity} seats</dd></div>
                  <div><dt>Registration closes</dt><dd>{new Date(event.registrationClosesAt).toLocaleString()}</dd></div>
                </dl>
                <div className="organizer-actions">
                  {event.status === 'DRAFT' && <>
                    <Button variant="outline" disabled={pending} onClick={() => { setEditing(event); setError(''); setNotice(''); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>Edit draft</Button>
                    <Button disabled={pending} onClick={() => void mutate(() => publishOrganizerEvent(event.id), 'Event published successfully.')}>Publish</Button>
                  </>}
                  {!['CANCELLED', 'COMPLETED'].includes(event.status) && <>
                    <Link className="organizer-link" to={'/organizer/events/' + event.id + '/reserved-capacity'}>Reserved capacity</Link>
                    <Button variant="outline" disabled={pending} onClick={() => {
                      if (window.confirm('Cancel this event? Affected students may receive a notification.')) {
                        void mutate(() => cancelOrganizerEvent(event.id), 'Event cancelled.');
                      }
                    }}>Cancel event</Button>
                  </>}
                </div>
              </article>
            ))}
          </section>
        )}
      </main>
    </div>
  );
}
