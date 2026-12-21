const tokenKey = 'campusevent.studentToken';

export interface EventDraft {
  title: string;
  description: string;
  capacity: number;
  registrationOpensAt: string;
  registrationClosesAt: string;
  startsAt: string;
  endsAt: string;
  cancellationDeadline: string;
}

export interface OrganizerEvent extends EventDraft {
  id: number;
  status: string;
  reservedGroup: string | null;
  reservedCapacity: number;
  reservationReleaseAt: string | null;
}

export interface ReservedCapacityPayload {
  reservedGroup: string | null;
  reservedSeats: number | null;
  reservedPercentage: number | null;
  reservationReleaseAt: string | null;
}

export interface ReservedCapacityResponse {
  eventId: number;
  totalCapacity: number;
  reservedGroup: string | null;
  reservedCapacity: number;
  generalCapacity: number;
  reservationReleaseAt: string | null;
}

async function organizerRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = sessionStorage.getItem(tokenKey);
  const headers = new Headers(options.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);

  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { error?: string; message?: string } | null;
    throw new Error(body?.message || body?.error || `Request failed (${response.status}).`);
  }
  return response.json() as Promise<T>;
}

export function listOrganizerEvents(signal?: AbortSignal) {
  return organizerRequest<OrganizerEvent[]>('/api/organizer/events', { signal });
}

export function getReservedCapacity(eventId: number, signal?: AbortSignal) {
  return organizerRequest<ReservedCapacityResponse>(
    `/api/organizer/events/${eventId}/reserved-capacity`,
    { signal },
  );
}

export function configureReservedCapacity(eventId: number, payload: ReservedCapacityPayload) {
  return organizerRequest<ReservedCapacityResponse>(
    `/api/organizer/events/${eventId}/reserved-capacity`,
    {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    },
  );
}
export function saveOrganizerEvent(draft: EventDraft, eventId?: number) {
  return organizerRequest<OrganizerEvent>(
    eventId === undefined ? '/api/organizer/events' : '/api/organizer/events/' + eventId,
    {
      method: eventId === undefined ? 'POST' : 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(draft),
    },
  );
}

export function publishOrganizerEvent(eventId: number) {
  return organizerRequest<OrganizerEvent>('/api/organizer/events/' + eventId + '/publish', {
    method: 'POST',
  });
}

export function cancelOrganizerEvent(eventId: number) {
  return organizerRequest<unknown>('/api/organizer/events/' + eventId + '/cancel', {
    method: 'POST',
  });
}
