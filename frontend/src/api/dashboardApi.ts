const tokenKey = 'campusevent.studentToken';

export interface EventStatistics {
  eventId: number;
  title: string;
  status: string;
  capacity: number;
  confirmedCount: number;
  occupiedCount: number;
  remainingSeats: number;
  waitingCount: number;
  attendedCount: number;
  noShowCount: number;
  attendancePopulation: number;
  occupancyRate: number;
  attendanceRate: number;
  noShowRate: number;
}

async function dashboardRequest(
  path: string,
  signal?: AbortSignal
) {
  const token = sessionStorage.getItem(tokenKey);

  if (!token) {
    throw new Error(
      'Please sign in with your organizer account.'
    );
  }

  const response = await fetch(path, {
    signal,
    headers: new Headers({
      Authorization: `Bearer ${token}`,
    }),
  });

  if (!response.ok) {
    if (response.status === 401) {
      sessionStorage.removeItem(tokenKey);
    }

    const messages: Record<number, string> = {
      401: 'Your session has expired. Please sign in again.',
      403: 'Only authorized organizers can access this information.',
      404: 'This event is unavailable.',
      503: 'The dashboard database is temporarily unavailable.',
    };

    throw new Error(
      messages[response.status] ??
      'Request failed. Please try again.'
    );
  }

  return response;
}

export async function listDashboardStatistics(
  signal?: AbortSignal
): Promise<EventStatistics[]> {

  const response = await dashboardRequest(
    '/api/organizer/dashboard/statistics',
    signal
  );

  return response.json();
}

export async function downloadParticipantsCsv(
  eventId: number
): Promise<void> {

  const response = await dashboardRequest(
    `/api/organizer/events/${eventId}/participants/export`
  );

  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const revokeUrl = URL.revokeObjectURL.bind(URL);

  const link = document.createElement('a');

  link.href = url;
  link.download = `event-${eventId}-participants.csv`;

  document.body.appendChild(link);

  try {
    link.click();
  } finally {
    link.remove();

    window.setTimeout(
      () => revokeUrl(url),
      1000
    );
  }
}
