import { useEffect, useState } from 'react';
import type { Event } from '../types/Event';
import { listStudentEvents } from './studentApi';

export function useStudentEvents() {
  const [events, setEvents] = useState<Event[]>([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const controller = new AbortController();
    listStudentEvents(controller.signal)
      .then(events => {
        if (!controller.signal.aborted) setEvents(events);
      })
      .catch(error => {
        if (!controller.signal.aborted) setError(error.message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, []);

  return { events, error, loading };
}
