// @vitest-environment jsdom

import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, expect, test, vi } from "vitest";
import App from "./App";

afterEach(() => {
  cleanup();
  sessionStorage.clear();
  vi.unstubAllGlobals();
});

test("renders the login page", () => {
  window.history.replaceState({}, "", "/login");

  render(<App />);

  expect(screen.getByRole("button", { name: /sign in/i })).toBeTruthy();
});

test.each([
  { seats: 2, status: 'CONFIRMED', button: /register now/i, path: '/registration/success' },
  { seats: 0, status: 'WAITLISTED', button: /join waiting list/i, path: '/registration/waitlisted' },
])('loads events and submits a $status registration', async ({ seats, status, button, path }) => {
  const studentToken = 'header.' + btoa(JSON.stringify({ role: 'STUDENT' })) + '.signature';
  const event = {
    id: 7,
    title: 'Campus workshop',
    description: 'A workshop for students.',
    startsAt: '2099-12-08T10:00:00Z',
    endsAt: '2099-12-08T12:00:00Z',
    registrationOpensAt: '2020-01-01T00:00:00Z',
    registrationClosesAt: '2099-12-07T23:00:00Z',
    capacity: 5,
    registeredCount: 5 - seats,
    remainingSeats: seats,
    status: 'PUBLISHED',
  };
  const fetchApi = vi.fn(async (url: string) => {
    switch (url) {
      case '/api/auth/login': return Response.json({ token: studentToken });
      case '/api/student/events': return Response.json([event]);
      case '/api/student/events/7/registrations': return Response.json({ status }, { status: 201 });
      default: throw new Error(`Unexpected URL ${url}`);
    }
  });
  vi.stubGlobal('fetch', fetchApi);
  window.history.replaceState({}, '', '/login');
  render(<App />);

  fireEvent.change(screen.getByLabelText(/university email/i), { target: { value: 'student@example.edu' } });
  fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'test-password' } });
  fireEvent.click(screen.getByRole('button', { name: /sign in/i }));
  expect(await screen.findByText(seats ? '2 seats available' : 'Event full')).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: /view details/i }));
  fireEvent.click(await screen.findByRole('button', { name: button }));
  await vi.waitFor(() => expect(window.location.pathname).toBe(path));
  expect(fetchApi).toHaveBeenCalledWith('/api/student/events/7/registrations', expect.objectContaining({
    method: 'POST',
    headers: new Headers({ Authorization: 'Bearer ' + studentToken }),
  }));
});

test('displays the authenticated student registrations and queue position', async () => {
  sessionStorage.setItem('campusevent.studentToken', 'student-token');
  const fetchApi = vi.fn(async () => Response.json([
    { id: 1, eventId: 4, eventTitle: 'Workshop', status: 'CONFIRMED', waitlistPosition: null },
    { id: 2, eventId: 5, eventTitle: 'Concert', status: 'WAITLISTED', waitlistPosition: 2 },
    { id: 3, eventId: 6, eventTitle: 'Seminar', status: 'CANCELLED', waitlistPosition: null },
  ]));
  vi.stubGlobal('fetch', fetchApi);
  window.history.replaceState({}, '', '/registrations');
  render(<App />);

  expect(await screen.findByText('CONFIRMED')).toBeTruthy();
  expect(screen.getByText('WAITLISTED')).toBeTruthy();
  expect(screen.getByText('#2')).toBeTruthy();
  expect(screen.getByText('CANCELLED')).toBeTruthy();
  expect(fetchApi).toHaveBeenCalledWith('/api/student/registrations', expect.objectContaining({
    headers: new Headers({ Authorization: 'Bearer student-token' }),
  }));
});

test.each([
  { status: 'WAITLISTED', button: 'Leave waiting list', suffix: '/waitlist' },
  { status: 'CONFIRMED', button: 'Cancel registration', suffix: '' },
])('cancels an eligible $status registration and reloads history', async ({ status, button, suffix }) => {
  sessionStorage.setItem('campusevent.studentToken', 'student-token');
  let withdrawn = false;
  const fetchApi = vi.fn(async (url: string, options?: RequestInit) => {
    if (url === `/api/student/registrations/2${suffix}` && options?.method === 'DELETE') {
      withdrawn = true;
      return new Response(null, { status: 204 });
    }
    return Response.json([{
      id: 2, eventId: 5, eventTitle: 'Concert',
      status: withdrawn ? 'CANCELLED' : status,
      waitlistPosition: !withdrawn && status === 'WAITLISTED' ? 2 : null,
      canWithdraw: !withdrawn && status === 'WAITLISTED',
      canCancel: !withdrawn && status === 'CONFIRMED',
    }]);
  });
  vi.stubGlobal('fetch', fetchApi);
  window.history.replaceState({}, '', '/registrations');
  render(<App />);

  fireEvent.click(await screen.findByRole('button', { name: button }));
  expect(await screen.findByText('CANCELLED')).toBeTruthy();
  expect(screen.queryByRole('button', { name: button })).toBeNull();
  expect(fetchApi).toHaveBeenCalledTimes(3);
});

test('shows the signed-in student notifications from the protected API', async () => {
  sessionStorage.setItem('campusevent.studentToken', 'student-token');
  const fetchApi = vi.fn(async () => Response.json([{
    id: 6, type: 'WAITLIST_PROMOTION', message: 'Your registration is confirmed.',
    createdAt: '2026-12-08T10:00:00Z', read: false,
  }]));
  vi.stubGlobal('fetch', fetchApi);
  window.history.replaceState({}, '', '/notifications');
  render(<App />);

  expect(await screen.findByText('Your registration is confirmed.')).toBeTruthy();
  expect(fetchApi).toHaveBeenCalledWith('/api/student/notifications', expect.objectContaining({
    headers: new Headers({ Authorization: 'Bearer student-token' }),
  }));
});

test('explains a rejected sign-in without mentioning the student account', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => new Response(null, { status: 401 })));
  window.history.replaceState({}, '', '/login?portal=organizer');
  render(<App />);

  fireEvent.change(screen.getByLabelText(/university email/i), { target: { value: 'organizer@example.edu' } });
  fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'wrong-password' } });
  fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

  expect((await screen.findByRole('alert')).textContent).toBe('Incorrect email or password.');
});

test('says the remaining seats are reserved when a student is waitlisted before the event is full', () => {
  window.history.replaceState(
    { usr: { event: { id: 7, title: 'Workshop', startDate: '2099-12-08T10:00:00Z', remainingSeats: 3 } } },
    '',
    '/registration/waitlisted',
  );
  render(<App />);

  expect(screen.getByText(/remaining seats are reserved for a student group/i)).toBeTruthy();
});
