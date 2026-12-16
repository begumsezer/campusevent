import http from 'k6/http';
import { check, sleep } from 'k6';
import { vu } from 'k6/execution';
import { Counter, Rate, Trend } from 'k6/metrics';

const registrations = new Counter('registration_requests');
const errors = new Rate('registration_errors');
const latency = new Trend('registration_latency', true);

const base = __ENV.BASE_URL || 'http://127.0.0.1:8088';
const users = Number(__ENV.VUS || 50);
export const options = {
  vus: users,
  duration: __ENV.DURATION || '5m',
  thresholds: {
    'http_req_duration{operation:registration}': ['p(95)<=500'],
    'http_req_failed{operation:registration}': ['rate<0.01'],
  },
};

export function setup() {
  const tokens = [];
  for (let id = 1; id <= users; id += 1) {
    const reply = http.post(`${base}/api/auth/login`, JSON.stringify({
      email: `b2-perf-${id}@example.invalid`,
      password: 'Password123!',
    }), { headers: { 'Content-Type': 'application/json' } });
    if (reply.status !== 200) throw new Error(`Synthetic login failed: ${reply.status}`);
    tokens.push(reply.json('token'));
  }

  const reply = http.get(`${base}/api/student/events`, {
    headers: { Authorization: `Bearer ${tokens[0]}` },
  });
  if (reply.status !== 200) throw new Error(`Synthetic events request failed: ${reply.status}`);
  const ids = reply.json().filter(event => event.title.startsWith('B2 performance event ')).map(event => event.id);
  if (ids.length !== 1000) throw new Error(`Expected 1000 synthetic events, found ${ids.length}`);
  return { tokens, ids };
}

export default function ({ tokens, ids }) {
  const eventId = ids[(vu.iterationInScenario + vu.idInTest - 1) % ids.length];
  const response = http.post(`${base}/api/student/events/${eventId}/registrations`, null, {
    headers: { Authorization: `Bearer ${tokens[vu.idInTest - 1]}` },
    tags: { operation: 'registration' },
    responseCallback: http.expectedStatuses(201),
  });
  registrations.add(1);
  errors.add(response.status !== 201);
  latency.add(response.timings.duration);
  check(response, { 'registration created': reply => reply.status === 201 });
  sleep(0.35);
}
