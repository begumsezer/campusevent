import type { Event } from '../types/Event';

export function getRemainingSeats(event: Event): number {
  return event.remainingSeats ?? Math.max(0, event.capacity - event.registeredCount);
}

export function isEventFull(event: Event): boolean {
  return getRemainingSeats(event) === 0;
}

export function getUpcomingEvents(
  events: Event[],
  now: Date
): Event[] {
  return events.filter(
    event =>
      event.status === 'PUBLISHED' &&
      new Date(event.startDate).getTime() > now.getTime()
  );
}
