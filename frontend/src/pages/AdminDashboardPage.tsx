import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  listAuditLogs,
  listOrganizers,
  updateOrganizerStatus,
  type AuditLogEntry,
  type OrganizerAccount,
} from '../api/adminApi';
import { signOut } from '../api/studentApi';
import Button from '../components/Button';
import './EventListPage.css';

export default function AdminDashboardPage() {
  const [organizers, setOrganizers] = useState<OrganizerAccount[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogEntry[]>([]);
  const [entityFilter, setEntityFilter] = useState<string>('ALL');
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState<number | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    Promise.all([
      listOrganizers(controller.signal),
      listAuditLogs(undefined, controller.signal),
    ])
      .then(([orgList, logs]) => {
        setOrganizers(orgList);
        setAuditLogs(logs);
        setError('');
      })
      .catch((err: unknown) => {
        if (err instanceof DOMException && err.name === 'AbortError') return;
        setError(err instanceof Error ? err.message : 'Failed to load administration data.');
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });

    return () => controller.abort();
  }, []);

  async function handleRefresh() {
    setLoading(true);
    setError('');
    try {
      const [orgList, logs] = await Promise.all([
        listOrganizers(),
        listAuditLogs(),
      ]);
      setOrganizers(orgList);
      setAuditLogs(logs);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load administration data.');
    } finally {
      setLoading(false);
    }
  }

  async function handleToggleStatus(organizer: OrganizerAccount) {
    setUpdatingId(organizer.id);
    setError('');
    try {
      const updated = await updateOrganizerStatus(organizer.id, !organizer.active);
      setOrganizers((prev) =>
        prev.map((item) => (item.id === updated.id ? updated : item)),
      );
      const refreshedLogs = await listAuditLogs();
      setAuditLogs(refreshedLogs);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update organizer status.');
    } finally {
      setUpdatingId(null);
    }
  }

  const filteredLogs =
    entityFilter === 'ALL'
      ? auditLogs
      : auditLogs.filter((entry) => entry.entityType === entityFilter);

  return (
    <div className="events-page">
      <header className="events-header">
        <div className="events-navbar">
          <Link to="/admin" className="events-logo">campus events.</Link>
          <nav className="events-nav">
            <Link to="/admin" className="nav-active" aria-current="page">Administration</Link>
            <Link to="/login" onClick={signOut}>Sign out</Link>
          </nav>
        </div>
      </header>
      <main style={{ maxWidth: 1040, margin: '0 auto', padding: '2rem 1rem' }}>
        <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
          <div>
            <h1>Admin Management & Audit History</h1>
            <p>Manage organizer account activation and review persisted event, registration, and account changes.</p>
          </div>
          <Button type="button" onClick={() => void handleRefresh()} disabled={loading}>
            {loading ? 'Refreshing...' : 'Refresh'}
          </Button>
        </header>

        {error && (
          <p role="alert" style={{ color: '#b91c1c', marginBottom: '1rem' }}>
            {error}
          </p>
        )}

        <section style={{ marginBottom: '2.5rem' }}>
          <h2>Organizer Accounts</h2>
          {loading && organizers.length === 0 ? (
            <p>Loading organizer accounts...</p>
          ) : organizers.length === 0 ? (
            <p>No organizer accounts found.</p>
          ) : (
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead>
                <tr>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>ID</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Full Name</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Email</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Status</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {organizers.map((organizer) => (
                  <tr key={organizer.id}>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{organizer.id}</td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{organizer.fullName}</td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{organizer.email}</td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>
                      {organizer.active ? 'ACTIVE' : 'INACTIVE'}
                    </td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>
                      <Button
                        type="button"
                        disabled={updatingId === organizer.id}
                        onClick={() => void handleToggleStatus(organizer)}
                      >
                        {updatingId === organizer.id
                          ? 'Saving...'
                          : organizer.active
                            ? 'Deactivate'
                            : 'Activate'}
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>

        <section>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.75rem' }}>
            <h2>Audit History</h2>
            <label>
              Entity filter:{' '}
              <select
                value={entityFilter}
                onChange={(event) => setEntityFilter(event.target.value)}
              >
                <option value="ALL">All</option>
                <option value="EVENT">Events</option>
                <option value="REGISTRATION">Registrations</option>
                <option value="USER">Accounts</option>
              </select>
            </label>
          </div>

          {loading && auditLogs.length === 0 ? (
            <p>Loading audit history...</p>
          ) : filteredLogs.length === 0 ? (
            <p>No audit records found.</p>
          ) : (
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead>
                <tr>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Timestamp</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Actor ID</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Action</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Entity</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>Old State</th>
                  <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '1px solid #ddd' }}>New State</th>
                </tr>
              </thead>
              <tbody>
                {filteredLogs.map((entry) => (
                  <tr key={entry.id}>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>
                      {new Date(entry.timestamp).toLocaleString()}
                    </td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>
                      {entry.actorId ?? '-'}
                    </td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{entry.actionType}</td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>
                      {entry.entityType} #{entry.entityId}
                    </td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{entry.oldState ?? '-'}</td>
                    <td style={{ padding: '0.5rem', borderBottom: '1px solid #eee' }}>{entry.newState ?? '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </main>
    </div>
  );
}
