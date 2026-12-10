# B21 test environment and pipeline evidence

## What this change proves

Registration and the waiting list are stored in PostgreSQL. A registration locks the event row with `SELECT FOR UPDATE` until its transaction commits. The partial unique index still rejects a second active registration for the same student and event.

The NFR-1 test uses Testcontainers PostgreSQL. It keeps the production waiting-list limit of 50% of capacity. Only that test sets `campusevents.waitlist.percent-of-capacity=300`, so an event of capacity 50 can accept 150 waiting-list registrations. Two hundred distinct students then produce exactly 50 `CONFIRMED` and 150 `WAITLISTED` rows, with no duplicate student. JUnit repeats that run 20 times.

## Pipeline failure that was found and fixed

After role-based security reached `main`, the backend workflow failed before any registration assertion ran. `WaitlistIntegrationTest` expected HTTP 200 or 404 and received HTTP 401. `WaitlistControllerTest` did not load because `JwtAuthenticationFilter` required `JwtService`, which the web slice did not provide.

Root cause: `/api/student/**` requires a student, and the older tests called those routes without authentication.

Correction: the integration test sends `Authorization: Bearer` with a student token. The controller slice provides a `JwtService` mock and a student user. The corrected run is [backend success 46872593024](https://github.com/begumsezer/campusevent/actions/runs/46872593024). The failing runs after security landed were [46848260223](https://github.com/begumsezer/campusevent/actions/runs/46848260223) and [46853013601](https://github.com/begumsezer/campusevent/actions/runs/46853013601).

## Process gate

Previously a green test job was the end of the workflow, so nothing stopped a later image build. The package job now starts only after the secret scan, backend tests, and frontend tests succeed. A failed test or a detected secret does not build or publish an image and does not start the test environment.

On a successful `main` build the same image is published to GitHub Container Registry. Every successful workflow also starts that image with PostgreSQL and requires `/actuator/health` to report `UP`.

## Not in this change

Attendance, event cancellation, and waiting-list promotion are not implemented on `main` yet, so this change does not pretend to test those workflows. CR-1 still needs the team's customer approval before anyone implements it. The Selenium acceptance test needs the browser flow and is not part of this change.
