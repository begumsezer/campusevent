const tokenKey = 'campusevent.studentToken';

export interface OrganizerAccount {
  id: number;
  email: string;
  fullName: string;
  role: 'ORGANIZER';
  active: boolean;
}

export interface AuditLogEntry {
  id: number;
  actorId: number | null;
  actionType: string;
  entityType: string;
  entityId: number;
  oldState: string | null;
  newState: string | null;
  timestamp: string;
}

async function adminRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = sessionStorage.getItem(tokenKey);
  const headers = new Headers(options.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);

  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { error?: string; message?: string } | null;
    throw new Error(body?.error || body?.message || `Request failed (${response.status}).`);
  }
  return response.json() as Promise<T>;
}

export function listOrganizers(signal?: AbortSignal) {
  return adminRequest<OrganizerAccount[]>('/api/admin/organizers', { signal });
}

export function updateOrganizerStatus(organizerId: number, active: boolean) {
  return adminRequest<OrganizerAccount>(`/api/admin/organizers/${organizerId}/status`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ active }),
  });
}

export function listAuditLogs(
  filters?: { entityType?: string; entityId?: number },
  signal?: AbortSignal,
) {
  const params = new URLSearchParams();
  if (filters?.entityType) params.set('entityType', filters.entityType);
  if (filters?.entityId !== undefined) params.set('entityId', String(filters.entityId));
  const query = params.toString();
  const path = query ? `/api/admin/audit-logs?${query}` : '/api/admin/audit-logs';
  return adminRequest<AuditLogEntry[]>(path, { signal });
}