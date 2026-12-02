
import { describe, it, expect } from 'vitest';
import {
  getRemainingSeats,
  isEventFull,
  getUpcomingEvents
} from './eventUtils';
import { mockEvents } from '../data/mockEvents';

describe('Event capacity', () => {
  it('should calculate remaining seats correctly', () => {
    expect(getRemainingSeats(mockEvents[0])).toBe(12);
  });

  it('should return zero seats for a full event', () => {
    expect(getRemainingSeats(mockEvents[1])).toBe(0);
  });

  it('should not return negative remaining seats', () => {
    const event = {
      ...mockEvents[0],
      registeredCount: 60
    };

    expect(getRemainingSeats(event)).toBe(0);
  });

  it('should identify a full event', () => {
    expect(isEventFull(mockEvents[1])).toBe(true);
  });

  it('should identify an event with available seats', () => {
    expect(isEventFull(mockEvents[0])).toBe(false);
  });
});

describe('Upcoming events', () => {
  const now = new Date('2026-12-01T10:00:00');

  it('should return four published upcoming events', () => {
    expect(getUpcomingEvents(mockEvents, now)).toHaveLength(4);
  });

  it('should exclude draft events', () => {
    const events = getUpcomingEvents(mockEvents, now);

    expect(events.some(event => event.status === 'DRAFT'))
      .toBe(false);
  });

  it('should exclude cancelled events', () => {
    const events = getUpcomingEvents(mockEvents, now);

    expect(events.some(event => event.status === 'CANCELLED'))
      .toBe(false);
  });

  it('should exclude past events', () => {
    const futureDate = new Date('2026-12-20T10:00:00');

    expect(getUpcomingEvents(mockEvents, futureDate))
      .toHaveLength(0);
  });
});
