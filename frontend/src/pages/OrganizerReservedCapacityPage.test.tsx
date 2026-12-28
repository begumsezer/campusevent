// @vitest-environment jsdom

import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import App from '../App';

beforeEach(() => {
  vi.stubEnv('TZ', 'Europe/Istanbul');
});

afterEach(() => {
  cleanup();
  sessionStorage.clear();
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

test('shows the release time in local time and saves it back unchanged', async () => {
  const policy = {
    eventId: 5,
    totalCapacity: 10,
    reservedGroup: 'CS_CLUB',
    reservedCapacity: 2,
    generalCapacity: 8,
    reservationReleaseAt: '2099-12-31T09:00:00Z',
  };
  const fetchApi = vi.fn(async (path: string, options?: RequestInit) => {
    void options;
    return path === '/api/organizer/events'
      ? Response.json([{ id: 5, title: 'Workshop', capacity: 10 }])
      : Response.json(policy);
  });
  vi.stubGlobal('fetch', fetchApi);
  window.history.replaceState({}, '', '/organizer/reserved-capacity');
  render(<App />);

  expect(await screen.findByDisplayValue('2099-12-31T12:00')).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: 'Save Reserved Capacity' }));
  expect(await screen.findByText(/^Saved: 2 reserved/)).toBeTruthy();

  const save = fetchApi.mock.calls.find(([, options]) => options?.method === 'PUT');
  expect(JSON.parse(String(save?.[1]?.body)).reservationReleaseAt).toBe('2099-12-31T09:00:00.000Z');
});
