# B2 evidence index
Tracking: [SCRUM-63 · B28 installation, rollback and process improvements](https://cbusofteng.atlassian.net/browse/SCRUM-63)

## Local verification environment

- Source baseline: `f20e578`. Previous main commit used for the rehearsal: `fc03400`.
- Windows host with Intel Core i7-11800H, 8 physical cores and 16 logical processors.
- Docker Desktop Linux engine 29.6.1 and Docker Compose 5.2.0. Docker exposed 16 CPUs and approximately 7.6 GiB RAM.
- PostgreSQL 16.14, Java 21, Node.js 22 build image, and k6 0.57.0.
- Isolated `campusb2` Compose project. The application used port 18088 and PostgreSQL used port 55442 on the host.
- k6 connected to the frontend over the Compose network. The frontend proxied registration requests to Spring Boot.
- The baseline Compose configuration started one service. The updated configuration started three services and verified health through the frontend.


## Independent installation

Use a clean clone and follow the root README. Record the participant's name or alias,
date, OS, Docker version, commit, commands attempted, startup result, health response,
and whether the demo student could sign in. Attach a screenshot or terminal output.
The participant should run the guide independently. Record any help or missing step.

Status: one independent installation recorded on 27 Dec 2026 (24 minutes, `v0.2.0`, no help from the team). Screenshots and tool versions are not attached to the record. [Record](SCRUM-63.md#independent-installation) and [local clean install and tagged rollback](SCRUM-63.md).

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

Status: retrospective evidence was skipped at the submitter's request. The Sprint Review record was unavailable.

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

## Local results

| Check | Result | Evidence |
| --- | --- | --- |
| Clean Compose install | All three services healthy. Flyway migrations and demo student sign-in succeeded. | [Services](evidence/compose-services.jsonl), [Health](evidence/deployment-health.json), [Deployment log](evidence/deployment.log), [Sign-in](evidence/demo-login.txt) |
| k6 registration test | 1,000 synthetic events and 10,000 synthetic users. 50 VUs for five minutes. 39,313 successful requests at 128.27 requests/s, with p95 at 66.93 ms and 0 unexpected errors. Both thresholds passed. | [Run log](evidence/k6-run.log), [Metrics](evidence/k6-summary.json) |
| Rollback rehearsal | Previous main commit fc03400 restored to UP in 18.81 seconds. The database retained all 39,321 registrations. Candidate images were restored afterwards. The repository had no previous release tag. | [Rollback result](evidence/rollback.json), [Persistence check](evidence/rollback-persistence.txt) |
| Local CI commands | 251 backend tests and 22 frontend tests passed. Core line coverage was 93.07%. Frontend lint and build passed. | [Results](evidence/local-tests.txt) |

GitHub Actions on main, GHCR publication, the v1.0.0 tag and release, and the final critical defect review remain pending.
