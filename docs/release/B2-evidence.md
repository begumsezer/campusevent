# B2 evidence index

## Independent installation

Use a clean clone and follow the root README. Record the participant's name or alias,
date, OS, Docker version, commit, commands attempted, startup result, health response,
and whether the demo student could sign in. Attach a screenshot or terminal output.
The participant should run the guide independently. Record any help or missing step.

Status: pending an independent participant's evidence.

## Performance procedure

Use an isolated Compose project and a fresh database volume. Do not reuse a volume
from another performance run because confirmed registrations would change the results.

```powershell
$env:APP_PORT = "18088"
$env:POSTGRES_PORT = "55442"
docker compose -p campusb2 up -d --build --wait
Get-Content performance/seed.sql -Raw | docker compose -p campusb2 exec -T postgres psql -U campus -d campusevents -v ON_ERROR_STOP=1
docker run --rm --network campusb2_default -e BASE_URL=http://frontend --mount "type=bind,source=$($PWD.Path)/performance,target=/scripts,readonly" grafana/k6:0.57.0 run /scripts/registrations.js
```

The SQL verifies exactly 1,000 performance events and 10,000 performance users.
The default workload is 50 virtual users for five minutes. The measured endpoint is
`POST /api/student/events/{eventId}/registrations`. Setup requests are outside the
registration thresholds. A successful response is HTTP 201. Record p95, requests
per second, error rate, and any failed thresholds.

## Rollback procedure

Place the verified previous frontend and backend images in the local image store.
Keep the same Compose project and database volume. Verify schema compatibility
with the previous backend before attempting the rehearsal.

```powershell
./scripts/rollback.ps1 -Project campusb2 -HealthUrl http://127.0.0.1:18088/health -BackendImage campusevent-backend:b2-previous -FrontendImage campusevent-frontend:b2-previous
```

The script records the restored images, the health response, and elapsed time.
The target is at most 600 seconds.

## Sprint Review and Retrospective

Attach the actual Sprint Review and Retrospective records, including participants
and decisions. For the second improvement, record the retrospective decision,
baseline measurement, implementation, follow-up measurement, and conclusion.
The three-service Compose change is a candidate improvement if it matches the
team's recorded decision.

## Release

- [CI workflow](../../.github/workflows/ci.yml) and [release workflow](../../.github/workflows/release.yml)
- [Draft v1.0.0 release notes](v1.0.0.md)
- Publish only after the installation, performance, coverage, rollback, and critical
  defect checks have been reviewed. The release workflow uses a `v1.0.0` tag on
  a commit with successful main CI and verifies the core line coverage threshold.
