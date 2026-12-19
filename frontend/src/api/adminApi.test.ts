import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { listAuditLogs, listOrganizers, updateOrganizerStatus } from './adminApi';

const storage = new Map<string, string>();

beforeEach(() => {
  storage.clear();
  vi.stubGlobal('sessionStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => {
      storage.set(key, value);
    },
    removeItem: (key: string) => {
      storage.delete(key);
    },
    clear: () => {
      storage.clear();
    },
  });
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  storage.clear();
});

describe('adminApi', () => {
  it('sends bearer token when listing organizers and updating status', async () => {
    sessionStorage.setItem('campusevent.studentToken', 'admin-jwt-token');

    const fetchMock = vi.fn()
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [{ id: 2, email: 'org@mcbu.edu.tr', fullName: 'Org', role: 'ORGANIZER', active: true }],
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ id: 2, email: 'org@mcbu.edu.tr', fullName: 'Org', role: 'ORGANIZER', active: false }),
      });

    vi.stubGlobal('fetch', fetchMock);

    const organizers = await listOrganizers();
    expect(organizers).toHaveLength(1);
    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      '/api/admin/organizers',
      expect.objectContaining({ headers: expect.any(Headers) }),
    );

    const updated = await updateOrganizerStatus(2, false);
    expect(updated.active).toBe(false);
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      '/api/admin/organizers/2/status',
      expect.objectContaining({
        method: 'PATCH',
        body: JSON.stringify({ active: false }),
      }),
    );
  });

  it('builds query parameters for audit log filtering', async () => {
    const fetchMock = vi.fn().mockResolvedValueOnce({
      ok: true,
      json: async () => [],
    });
    vi.stubGlobal('fetch', fetchMock);

    await listAuditLogs({ entityType: 'EVENT', entityId: 42 });

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/admin/audit-logs?entityType=EVENT&entityId=42',
      expect.any(Object),
    );
  });
});