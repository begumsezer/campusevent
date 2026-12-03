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
      case '/api/auth/login': return Response.json({ token: 'student-token' });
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
    headers: new Headers({ Authorization: 'Bearer student-token' }),
  }));
});
