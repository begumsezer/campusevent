
import type { Event } from '../types/Event';

export function isRegistrationOpen(
  event: Event,
  now: Date
): boolean {
  const currentTime = now.getTime();

  const deadlineTime = new Date(
    event.registrationDeadline
  ).getTime();

  const startTime = new Date(
    event.startDate
  ).getTime();

  const isPublished = event.status === 'PUBLISHED';
  const isBeforeDeadline = currentTime <= deadlineTime;
  const isBeforeStart = currentTime < startTime;

  return isPublished &&
    isBeforeDeadline &&
    isBeforeStart;
}
