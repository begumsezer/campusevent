
import { describe, it, expect } from 'vitest';
import { isRegistrationOpen } from './registration';
import { mockEvents } from '../data/mockEvents';

describe('Registration eligibility', () => {
  const event = mockEvents[0];

  it('should close registration after the deadline', () => {
    const now = new Date('2026-12-08T10:00:00');

    expect(isRegistrationOpen(event, now)).toBe(false);
  });

  it('should allow registration before the deadline', () => {
    const now = new Date('2026-12-06T10:00:00');

    expect(isRegistrationOpen(event, now)).toBe(true);
  });

  it('should close registration exactly at the deadline', () => {
    const now = new Date(event.registrationDeadline);

    expect(isRegistrationOpen(event, now)).toBe(false);
  });

  it('should close registration after the event starts', () => {
    const now = new Date('2026-12-08T15:00:00');

    const testEvent = {
      ...event,
      registrationDeadline: '2026-12-09T23:59:00'
    };

    expect(isRegistrationOpen(testEvent, now)).toBe(false);
  });

  it('should not allow registration for draft events', () => {
    const now = new Date('2026-12-06T10:00:00');

    expect(isRegistrationOpen(mockEvents[4], now)).toBe(false);
  });

  it('should not allow registration for cancelled events', () => {
    const now = new Date('2026-12-06T10:00:00');

    expect(isRegistrationOpen(mockEvents[5], now)).toBe(false);
  });
});
