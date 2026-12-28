import type { Event } from '../types/Event';

const tokenKey = 'campusevent.studentToken';

export function signOut() {
  sessionStorage.removeItem(tokenKey);
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  statusMessages: Record<number, string> = {},
): Promise<T> {
  const token = sessionStorage.getItem(tokenKey);
  const headers = new Headers(options.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);

  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    const messages: Record<number, string> = {
      401: 'Please sign in with your student account.',
      403: 'This action requires a student account.',
      404: 'The requested event or service is unavailable.',
      409: 'This registration conflicts with an existing registration.',
      503: 'Notifications are temporarily unavailable.',
      422: 'This action is no longer available. Refresh the page to see your current options.',
      ...statusMessages,
    };
    const error = await response.json().catch(() => null) as { code?: string } | null;
    const registrationErrors: Record<string, string> = {
      DUPLICATE_REGISTRATION: 'You already have a registration for this event.',
      OVERLAPPING_EVENT_REGISTRATION: 'You already have a registration for another event at the same time.',
      REGISTRATION_CLOSED: 'Registration is closed.',
      WAITLIST_FULL: 'The waiting list is full.',
    };
    if (response.status === 401) signOut();
    throw new Error((error?.code && registrationErrors[error.code]) ||
      messages[response.status] || 'The request failed. Please try again.');
  }
  return response.status === 204 ? undefined as T : response.json() as Promise<T>;
}

export async function signIn(email: string, password: string) {
  signOut();
  const { token } = await request<{ token: string }>('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  }, { 401: 'Incorrect email or password.' });
  const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  const { role } = JSON.parse(atob(payload)) as { role?: string };
  sessionStorage.setItem(tokenKey, token);
  return role;
}

type StudentEventResponse = Pick<Event,
  'id' | 'title' | 'description' | 'capacity' | 'registeredCount' | 'remainingSeats' | 'status'
> & {
  startsAt: string;
  endsAt: string;
  registrationOpensAt: string;
  registrationClosesAt: string;
};

export async function listStudentEvents(signal: AbortSignal): Promise<Event[]> {
  const events = await request<StudentEventResponse[]>('/api/student/events', { signal });
  return events.map(event => ({
    ...event,
    description: event.description ?? '',
    startDate: event.startsAt,
    endDate: event.endsAt,
    registrationDeadline: event.registrationClosesAt,
  }));
}

export function registerForEvent(eventId: number) {
  return request<{ status: 'CONFIRMED' | 'WAITLISTED' }>(
    `/api/student/events/${eventId}/registrations`,
    { method: 'POST' },
  );
}

export interface StudentRegistration {
  id: number;
  eventId: number;
  eventTitle: string | null;
  startsAt: string | null;
  status: 'CONFIRMED' | 'WAITLISTED' | 'CANCELLED' | 'ATTENDED' | 'NO_SHOW';
  waitlistPosition: number | null;
  canWithdraw: boolean;
  canCancel: boolean;
}

export function cancelRegistration(registrationId: number) {
  return request<void>(`/api/student/registrations/${registrationId}`, { method: 'DELETE' });
}

export function withdrawFromWaitlist(registrationId: number) {
  return request<void>(`/api/student/registrations/${registrationId}/waitlist`, { method: 'DELETE' });
}

export function listStudentRegistrations(signal: AbortSignal) {
  return request<StudentRegistration[]>('/api/student/registrations', { signal });
}

export interface StudentNotification {
  id: number;
  type: string;
  message: string;
  createdAt: string;
  read: boolean;
}

export function listStudentNotifications(signal: AbortSignal) {
  return request<StudentNotification[]>('/api/student/notifications', { signal });
}
