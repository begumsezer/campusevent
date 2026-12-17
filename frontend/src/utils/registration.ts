
import type { Event } from '../types/Event';

export function isRegistrationOpen(
  event: Event,
  now: Date
): boolean {
  const currentTime = now.getTime();

  const startTime = new Date(
    event.startDate
  ).getTime();

  const isPublished = event.status === 'PUBLISHED';
  const isAfterOpening = !event.registrationOpensAt ||
    currentTime >= new Date(event.registrationOpensAt).getTime();
  const isBeforeStart = currentTime < startTime;

  return isPublished &&
    isAfterOpening &&
    currentTime < new Date(event.registrationDeadline).getTime() &&
    isBeforeStart;
}
