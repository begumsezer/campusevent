
# B26 — Organizer Dashboard and CSV Export API

## Requirement traceability

B26 implements organizer statistics (UR-6) and participant CSV export
(UR-7 / SR-14). The SRS Q-9 explicitly excludes WAITLISTED registrations.
ATTENDED and NO_SHOW are the persisted attendance outcomes of previously
confirmed participants, so they are retained in the export alongside
current CONFIRMED registrations.

## Authentication and authorization

All three endpoints require an Authorization header containing a valid
Bearer JWT for an active ORGANIZER account.

The authenticated organizer's ID is resolved through the current
persistent user repository, never accepted as a client-supplied parameter.

Database queries are also scoped to that organizer and check the
account's current role and active state.

The current repository configuration activates JdbcUserRepository
through the b17-db Spring profile. The dashboard therefore requires
this profile.

The coordinated persistent deployment can activate postgres,b17-db.
The existing JDBC user and registration implementations are primary
when b17-db is active.

The deployment owner must verify the shared configuration before
enabling it.

Dashboard access fails with HTTP 503 if b17-db is not active.
It never substitutes mock statistics or in-memory account IDs.

## Endpoints

| Method | Path | Successful response |
|---|---|---|
| GET | /api/organizer/dashboard | JSON array containing the organizer's events |
| GET | /api/organizer/events/{eventId}/statistics | JSON statistics for one owned event |
| GET | /api/organizer/events/{eventId}/participants/export | UTF-8 CSV attachment |

### HTTP status codes

- HTTP 200: Successful operation.
- HTTP 401: Missing or invalid authentication.
- HTTP 403: Wrong role, inactive account or account unavailable.
- HTTP 404: Requested event is missing or belongs to another organizer.
- HTTP 503: Persistent user authentication profile unavailable.

The API does not reveal whether an inaccessible event exists.

Other infrastructure failures follow the application's standard
error handling.

## Event statistics example

Request:

```http
GET /api/organizer/events/42/statistics
Authorization: Bearer <organizer-jwt>
Accept: application/json
```

Example response (illustrative):

```json
{
  "eventId": 42,
  "title": "Campus Workshop",
  "status": "PUBLISHED",
  "capacity": 100,
  "confirmedCount": 40,
  "occupiedCount": 80,
  "remainingSeats": 20,
  "waitingCount": 15,
  "attendedCount": 30,
  "noShowCount": 10,
  "attendancePopulation": 40,
  "occupancyRate": 40.00,
  "attendanceRate": 75.00,
  "noShowRate": 25.00
}
```

## Statistical definitions

- capacity: Current stored event capacity.
- confirmedCount: Registrations whose current status is CONFIRMED.
- occupiedCount: CONFIRMED + ATTENDED + NO_SHOW, consistent with
  the current EventCapacityService business rule.
- remainingSeats: max(0, capacity - occupiedCount).
- waitingCount: WAITLISTED registrations.
- attendedCount: Registrations currently in the ATTENDED state.
- noShowCount: Registrations currently in the NO_SHOW state.
- attendancePopulation: ATTENDED + NO_SHOW.

Unmarked CONFIRMED participants are not presumed absent.

### Statistical formulas

Occupancy Rate:

confirmedCount / capacity * 100

Attendance Rate:

attendedCount / attendancePopulation * 100

No-show Rate:

noShowCount / attendancePopulation * 100

Remaining Seats:

max(0, capacity - occupiedCount)

The occupancy rate follows the B26 acceptance criterion and is
distinct from physical occupied-seat utilization after attendance
changes.

All rates are percentages rounded to two decimal places.

A zero denominator produces 0.00.

An inconsistent occupancy rate above 100 is not silently hidden.

Events with no registrations remain visible.

Cancelled registrations do not contribute to these counts.

Remaining seat count alone does not mean registration is open;
event state and registration window restrictions still apply.

Data is recalculated from the committed database state on every
request.

## CSV export

Request:

```http
GET /api/organizer/events/42/participants/export
Authorization: Bearer <organizer-jwt>
Accept: text/csv
```

Response headers:

```http
Content-Type: text/csv;charset=UTF-8
Content-Disposition: attachment; filename="event-42-participants.csv"
Cache-Control: no-store
```

### CSV columns

- Registration ID
- Student ID
- Full Name
- Attendance Status
- Registered At

### Eligible registrations

Only CONFIRMED, ATTENDED and NO_SHOW registration rows for the
owned event are included.

WAITLISTED and CANCELLED registrations are excluded.

Rows are ordered by join time and then registration ID.

An empty owned event produces a header-only CSV file.

### Encoding and security

- UTF-8 encoding without a byte order mark.
- UTC ISO-8601 timestamps.
- CRLF line endings.
- Quoted CSV fields.
- Embedded quotes are escaped by doubling them.
- Formula-like values are prefixed with an apostrophe.
- Leading whitespace and control characters are considered when
  detecting formula-like values.
- Passwords, password hashes, email addresses and authentication
  tokens are excluded from the CSV projection.

CSV importers should treat names as text. Re-saving or transforming
CSV in a spreadsheet may remove protections.

## Frontend handoff

1. Add an organizer-only dashboard route and load
   GET /api/organizer/dashboard using the existing authenticated
   API pattern. Do not use mock events for this page.

2. Display all required statistics with the definitions above.

3. Show an empty-state message when the array is empty.

4. Handle loading states and HTTP 401, 403 and 503 errors.

5. For CSV download, send the Bearer JWT using the existing API client.

6. Check the response status and read the response as a Blob.

7. Use a temporary object URL and download filename
   event-{eventId}-participants.csv.

8. Revoke the object URL after the download is initiated.

9. Never put the authentication token in the URL.

10. Verify the actual organizer interface against the persistent
    backend and confirm the CSV opens as expected.

## Verification

### DashboardServiceTest

Verifies statistical calculations, profile protection and service
authorization behavior.

### CsvExportServiceTest

Verifies UTF-8 encoding, field quoting, embedded line breaks,
empty export and spreadsheet formula protection.

### DashboardIntegrationTest

Uses real PostgreSQL 16 through Testcontainers, actual JDBC
repositories, login-issued JWTs and MockMvc endpoints.

Verifies current database updates, ownership isolation,
CSV content and access restrictions.

Run the existing backend CI:

```bash
./mvnw -B verify
```

Java 21 and Docker are required for the complete test suite.

The integration test uses its own disposable PostgreSQL container
and does not require a production database password.

Verify actual test counts and CI output before recording a
successful result.

Full B26 completion also requires frontend integration and
coordinated deployment profile activation.
