// @vitest-environment jsdom

import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
  within
} from '@testing-library/react';

import {
  afterEach,
  expect,
  test,
  vi
} from 'vitest';

import App from '../App';

import type {
  EventStatistics
} from '../api/dashboardApi';

const event: EventStatistics = {
  eventId: 42,
  title: 'Campus workshop',
  status: 'PUBLISHED',
  capacity: 20,
  confirmedCount: 10,
  occupiedCount: 15,
  remainingSeats: 5,
  waitingCount: 3,
  attendedCount: 4,
  noShowCount: 1,
  attendancePopulation: 5,
  occupancyRate: 50,
  attendanceRate: 80,
  noShowRate: 20,
};

afterEach(() => {
  cleanup();
  sessionStorage.clear();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

function openDashboard() {

  sessionStorage.setItem(
    'campusevent.studentToken',
    'organizer-token'
  );

  window.history.replaceState(
    {},
    '',
    '/organizer/dashboard'
  );

  render(<App />);
}

test('displays organizer event statistics', async () => {

  const fetchApi = vi.fn(
    async () => Response.json([event])
  );

  vi.stubGlobal('fetch', fetchApi);

  openDashboard();

  const heading = await screen.findByRole(
    'heading',
    { name: event.title }
  );

  const card = heading.closest('article')!;

  expect(
    within(card).getByText('50.00%')
  ).toBeTruthy();

  expect(
    within(card).getByText('80.00%')
  ).toBeTruthy();

  expect(
    within(card).getByText('20.00%')
  ).toBeTruthy();

  expect(
    within(card)
      .getByText('Remaining seats')
      .nextElementSibling?.textContent
  ).toBe('5');

  expect(fetchApi).toHaveBeenCalledWith(
    '/api/organizer/dashboard/statistics',
    expect.objectContaining({
      headers: new Headers({
        Authorization: 'Bearer organizer-token',
      }),
    })
  );

  fireEvent.change(
    screen.getByLabelText(/search events/i),
    {
      target: { value: 'unmatched' },
    }
  );

  expect(
    screen.getByRole('heading', {
      name: /no matching events/i,
    })
  ).toBeTruthy();
});

test('refreshes statistics and displays empty state', async () => {

  const fetchApi = vi.fn()
    .mockResolvedValueOnce(Response.json([event]))
    .mockResolvedValueOnce(Response.json([]));

  vi.stubGlobal('fetch', fetchApi);

  openDashboard();

  await screen.findByRole('heading', {
    name: event.title,
  });

  fireEvent.click(
    screen.getByRole('button', {
      name: /refresh/i,
    })
  );

  expect(
    await screen.findByRole('heading', {
      name: /no organizer events found/i,
    })
  ).toBeTruthy();

  expect(fetchApi).toHaveBeenCalledTimes(2);
});

test('handles unauthorized dashboard access', async () => {

  vi.stubGlobal(
    'fetch',
    vi.fn(async () =>
      new Response(null, { status: 403 })
    )
  );

  openDashboard();

  expect(
    await screen.findByRole('alert')
  ).toBeTruthy();

  expect(
    screen.queryByRole('button', {
      name: /download participants/i,
    })
  ).toBeNull();
});

test('downloads authenticated participant CSV', async () => {

  const fetchApi = vi.fn(async (path: string) => {

    if (path.endsWith('/statistics')) {
      return Response.json([event]);
    }

    return new Response(
      'Name,Status\r\nÇağla,ATTENDED\r\n',
      {
        headers: {
          'Content-Type': 'text/csv;charset=UTF-8',
        },
      }
    );
  });

  vi.stubGlobal('fetch', fetchApi);

  const createObjectURL = vi.fn(
    () => 'blob:participants'
  );

  const revokeObjectURL = vi.fn();

  const NativeURL = URL;

  vi.stubGlobal(
    'URL',
    class extends NativeURL {

      static createObjectURL = createObjectURL;

      static revokeObjectURL = revokeObjectURL;
    }
  );

  const click = vi
    .spyOn(HTMLAnchorElement.prototype, 'click')
    .mockImplementation(
      function (this: HTMLAnchorElement) {

        expect(this.download).toBe(
          'event-42-participants.csv'
        );

        expect(this.getAttribute('href')).toBe(
          'blob:participants'
        );
      }
    );

  openDashboard();

  fireEvent.click(
    await screen.findByRole('button', {
      name: /download participants csv/i,
    })
  );

  await waitFor(() =>
    expect(click).toHaveBeenCalledOnce()
  );

  expect(createObjectURL).toHaveBeenCalledOnce();

  expect(fetchApi).toHaveBeenCalledWith(
    '/api/organizer/events/42/participants/export',
    expect.objectContaining({
      headers: new Headers({
        Authorization: 'Bearer organizer-token',
      }),
    })
  );
});

test('redirects organizer login to dashboard', async () => {

  const fetchApi = vi.fn(async (path: string) => {

    if (path === '/api/auth/login') {
      return Response.json({
        token: 'organizer-token',
      });
    }

    return Response.json([event]);
  });

  vi.stubGlobal('fetch', fetchApi);

  window.history.replaceState(
    {},
    '',
    '/login?portal=organizer'
  );

  render(<App />);

  fireEvent.change(
    screen.getByLabelText(/university email/i),
    {
      target: {
        value: 'organizer@example.edu',
      },
    }
  );

  fireEvent.change(
    screen.getByLabelText(/password/i),
    {
      target: {
        value: 'test-password',
      },
    }
  );

  fireEvent.click(
    screen.getByRole('button', {
      name: /sign in/i,
    })
  );

  expect(
    await screen.findByRole('heading', {
      name: event.title,
    })
  ).toBeTruthy();

  expect(window.location.pathname).toBe(
    '/organizer/dashboard'
  );
});
