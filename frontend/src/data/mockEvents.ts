
import type { Event } from '../types/Event';

export const mockEvents: Event[] = [
  {
    id: 1,
    title: 'AI & Future Technologies',
    description: 'Explore the future of artificial intelligence and emerging technologies.',
    category: 'Technology',
    location: 'Main Auditorium',
    startDate: '2026-12-08T14:00:00',
    endDate: '2026-12-08T16:00:00',
    registrationDeadline: '2026-12-07T23:59:00',
    capacity: 50,
    registeredCount: 38,
    status: 'PUBLISHED'
  },
  {
    id: 2,
    title: 'Campus Career Day',
    description: 'Meet industry professionals and discover career opportunities.',
    category: 'Career',
    location: 'Conference Hall',
    startDate: '2026-12-10T10:00:00',
    endDate: '2026-12-10T15:00:00',
    registrationDeadline: '2026-12-09T23:59:00',
    capacity: 100,
    registeredCount: 100,
    status: 'PUBLISHED'
  },
  {
    id: 3,
    title: 'Creative Design Workshop',
    description: 'Develop your creativity through hands-on design activities.',
    category: 'Workshop',
    location: 'Design Studio',
    startDate: '2026-12-12T13:00:00',
    endDate: '2026-12-12T16:00:00',
    registrationDeadline: '2026-12-11T23:59:00',
    capacity: 30,
    registeredCount: 22,
    status: 'PUBLISHED'
  },
  {
    id: 4,
    title: 'Campus Music Festival',
    description: 'Enjoy live music and performances by university students.',
    category: 'Social',
    location: 'Campus Garden',
    startDate: '2026-12-15T17:00:00',
    endDate: '2026-12-15T21:00:00',
    registrationDeadline: '2026-12-14T23:59:00',
    capacity: 200,
    registeredCount: 145,
    status: 'PUBLISHED'
  },
  {
    id: 5,
    title: 'Photography Workshop',
    description: 'Learn the fundamentals of photography.',
    category: 'Workshop',
    location: 'Art Studio',
    startDate: '2026-12-16T14:00:00',
    endDate: '2026-12-16T16:00:00',
    registrationDeadline: '2026-12-15T23:59:00',
    capacity: 25,
    registeredCount: 0,
    status: 'DRAFT'
  },
  {
    id: 6,
    title: 'Campus Sports Tournament',
    description: 'Participate in university sports activities.',
    category: 'Sports',
    location: 'Sports Center',
    startDate: '2026-12-18T10:00:00',
    endDate: '2026-12-18T17:00:00',
    registrationDeadline: '2026-12-17T23:59:00',
    capacity: 80,
    registeredCount: 20,
    status: 'CANCELLED'
  }
];
