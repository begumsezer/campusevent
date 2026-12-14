
# B26 — Organizer Dashboard and CSV Export API

## Requirement Traceability

B26 implements organizer statistics (UR-6) and participant CSV export
(UR-7 / SR-14).

The SRS Q-9 excludes WAITLISTED registrations from participant exports.

ATTENDED and NO_SHOW represent attendance outcomes of previously
confirmed participants and are therefore included alongside current
CONFIRMED registrations.

## Authentication and Authorization

All endpoints require an Authorization header containing a valid
Bearer JWT for an active ORGANIZER account.

The authenticated organizer's ID is resolved through the current
persistent user repository.

Organizer IDs are never accepted as client-supplied parameters.

Database queries are scoped to the authenticated organizer and
validate the account's current role and active state.

The current repository configuration activates JdbcUserRepository
through the b17-db Spring profile.

The dashboard requires persistent user authentication through this
profile.

The coordinated persistent deployment can activate:

postgres,b17-db

The existing JDBC user and registration implementations are primary
when b17-db is active.

The deployment owner must verify the shared configuration before
enabling it.

Dashboard requests return HTTP 503 if persistent user authentication
is unavailable.

The dashboard never substitutes mock statistics or in-memory account
IDs for persistent database records.

## REST API Endpoints

| Method | Path | Successful Response |
|---|---|---|
| GET | /api/organizer/dashboard/statistics | JSON array containing the organizer's event statistics |
| GET | /api/organizer/events/{eventId}/statistics | JSON statistics for one owned event |
| GET | /api/organizer/events/{eventId}/participants/export | UTF-8 CSV attachment |

### Endpoint Compatibility

The B26 dashboard statistics endpoint is:

/api/organizer/dashboard/statistics

The existing endpoint:

/api/organizer/dashboard

is reserved for the existing authentication and role-based access
control infrastructure.

The separate statistics endpoint avoids ambiguous Spring MVC
request mappings and preserves existing authorization tests.

### HTTP Status Codes

- HTTP 200: Successful operation.
- HTTP 401: Missing or invalid authentication.
- HTTP 403: Incorrect role, inactive account or unavailable account.
- HTTP 404: Requested event does not exist or belongs to another
  organizer.
- HTTP 503: Persistent user authentication profile unavailable.

The API does not reveal whether an inaccessible event exists.

Other infrastructure failures follow the application's standard
error handling.

## Organizer Dashboard Example

Request:

    GET /api/organizer/dashboard/statistics
    Authorization: Bearer <organizer-jwt>
    Accept: application/json

The response contains a JSON array of events owned by the
authenticated organizer.

An organizer without events receives an empty JSON array.

## Individual Event Statistics Example

Request:

    GET /api/organizer/events/42/statistics
    Authorization: Bearer <organizer-jwt>
    Accept: application/json

Example response:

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

The response above contains illustrative values.

Actual responses are calculated from current PostgreSQL records.

## Statistical Definitions

- capacity: Current stored event capacity.
- confirmedCount: Registrations currently in CONFIRMED status.
- occupiedCount: CONFIRMED + ATTENDED + NO_SHOW registrations.
- remainingSeats: Available seats after occupied seats are deducted.
- waitingCount: Registrations currently in WAITLISTED status.
- attendedCount: Registrations currently in ATTENDED status.
- noShowCount: Registrations currently in NO_SHOW status.
- attendancePopulation: ATTENDED + NO_SHOW registrations.

Unmarked CONFIRMED participants are not automatically classified
as absent.

### Statistical Formulas

Occupancy Rate:

    confirmedCount / capacity * 100

Occupied Seats:

    confirmedCount + attendedCount + noShowCount

Remaining Seats:

    max(0, capacity - occupiedCount)

Attendance Population:

    attendedCount + noShowCount

Attendance Rate:

    attendedCount / attendancePopulation * 100

No-show Rate:

    noShowCount / attendancePopulation * 100

The occupancy rate follows the B26 acceptance criterion and is
distinct from occupied-seat utilization following attendance changes.

All percentage values are rounded to two decimal places.

A zero denominator produces 0.00.

An inconsistent occupancy rate above 100 is not silently hidden.

Events without registrations remain visible and return valid
zero-valued registration statistics.

Cancelled registrations do not contribute to statistical counts.

Remaining seat count does not independently indicate that event
registration is open.

Event lifecycle and registration window restrictions remain
applicable.

Statistics are recalculated from committed database records on
every request.

## CSV Export

Request:

    GET /api/organizer/events/42/participants/export
    Authorization: Bearer <organizer-jwt>
    Accept: text/csv

Response headers:

    Content-Type: text/csv;charset=UTF-8
    Content-Disposition: attachment; filename="event-42-participants.csv"
    Cache-Control: no-store
    X-Content-Type-Options: nosniff

### CSV Columns

- Registration ID
- Student ID
- Full Name
- Attendance Status
- Registered At

### Example CSV Content

    Registration ID,Student ID,Full Name,Attendance Status,Registered At
    "101","25","Ayşe Yılmaz","ATTENDED","2026-12-18T10:00:00Z"
    "102","36","Mehmet Çelik","NO_SHOW","2026-12-18T10:05:00Z"

The example contains illustrative participant information.

### Eligible Registrations

Only registration records with the following statuses are exported:

- CONFIRMED
- ATTENDED
- NO_SHOW

The following statuses are excluded:

- WAITLISTED
- CANCELLED

Only participants belonging to the requested event are included.

The requested event must belong to the authenticated organizer.

Records are ordered by registration timestamp and registration ID.

An empty participant list produces a valid CSV file containing
only descriptive column headers.

## CSV Encoding and Security

The export implementation provides:

- UTF-8 encoding without a byte order mark.
- UTC ISO-8601 registration timestamps.
- CRLF line endings.
- Quoted CSV fields.
- Escaping of commas and embedded quotation marks.
- Support for embedded line breaks.
- Spreadsheet formula injection protection.
- Leading whitespace and control character detection.
- Organizer ownership restrictions.
- Secure attachment response headers.
- No-store cache restrictions.

Formula-like values are prefixed with an apostrophe to prevent
spreadsheet formula evaluation.

Passwords, password hashes, email addresses, authentication tokens
and unrelated personal information are excluded from the CSV
projection.

CSV importers should treat participant names as text.

Re-saving or transforming CSV files in spreadsheet applications
may remove formula injection protections.

## Frontend Integration

1. Create an organizer-only dashboard route.

2. Retrieve event statistics from:

   GET /api/organizer/dashboard/statistics

3. Use the existing authenticated API client.

4. Do not use mock events or mock statistical data.

5. Display total capacity, confirmed registrations, remaining seats,
   waiting-list length, attendance counts and percentage rates.

6. Show an empty-state message when no events are returned.

7. Handle loading states and HTTP 401, 403 and 503 responses.

8. Use the individual event statistics endpoint when displaying
   detailed event information.

9. Provide a CSV export button for each owned event.

10. Send an authenticated GET request to:

    /api/organizer/events/{eventId}/participants/export

11. Verify the HTTP response status before downloading the file.

12. Read the response as a Blob.

13. Create a temporary object URL.

14. Download the file using the filename:

    event-{eventId}-participants.csv

15. Revoke the temporary object URL after the download is initiated.

16. Never include authentication tokens in the request URL.

17. Verify the organizer interface against the persistent backend
    and confirm that CSV files open correctly.

## Testing and Verification

### DashboardServiceTest

Contains 11 unit tests covering:

- Statistical calculations.
- Empty event handling.
- Attendance population definitions.
- Percentage rounding.
- Remaining seat boundaries.
- Organizer-scoped retrieval.
- Unauthorized event access.
- Inactive and non-organizer accounts.
- Persistent authentication profile protection.
- Missing authenticated identity.
- Header-only CSV export.

### CsvExportServiceTest

Contains 6 unit tests covering:

- Empty participant export.
- UTF-8 characters.
- Comma and quotation mark escaping.
- Embedded line breaks.
- Spreadsheet formula injection protection.
- Eligible attendance statuses and sensitive data exclusion.

### DashboardIntegrationTest

Contains 7 PostgreSQL integration tests covering:

- Current database-backed statistical calculations.
- Registration and attendance updates.
- Organizer-specific event listing.
- Empty event statistics.
- UTF-8 CSV content.
- Header-only CSV exports.
- Cross-organizer access restrictions.
- Authentication and organizer role enforcement.
- Account deactivation and role changes.

The integration tests use PostgreSQL 16 through Testcontainers,
actual JDBC repositories, authenticated JWTs and MockMvc endpoints.

### Running the Backend Tests

    ./mvnw -B verify

Java 21 and Docker are required for the complete test suite.

The integration tests use a disposable PostgreSQL container and
do not require a production database password.

Actual execution results must be verified through the backend CI
and Maven test reports before recording a successful result.

## Endpoint Mapping Resolution

The dashboard statistics endpoint was moved from:

    /api/organizer/dashboard

to:

    /api/organizer/dashboard/statistics

This change resolves the ambiguous Spring MVC mapping with the
existing TestProtectedController.

Existing authentication endpoints and role-based access control
tests remain unchanged.

The DashboardIntegrationTest uses the updated endpoint.

Individual event statistics and CSV export endpoints remain
unchanged.

## Completion Notes

The backend implementation includes statistical calculations,
database queries, authorization, CSV generation and automated
test coverage.

Full B26 completion requires successful backend CI verification,
persistent deployment configuration and organizer frontend
integration.

The frontend must use the updated dashboard statistics endpoint.
