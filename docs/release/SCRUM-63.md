# SCRUM-63 / B28 · Install and rollback

[Pre-release](https://github.com/begumsezer/campusevent/releases/tag/v0.2.0) · [Recorded probes](evidence/scrum63-v020.json) · [Setup at the tested revision](https://github.com/begumsezer/campusevent/blob/04d1dd2617e98b65493a24fa1f7a3ce170bdeb49/README.md)

## Local rehearsal, 2026-12-27

A fresh clone of v0.2.0 ran in a dedicated Compose project on Windows, Docker Desktop with Docker 29.6.1 and Compose 5.2.0. The host used cached build layers. Separate image names, host ports and a fresh PostgreSQL volume isolated the run from the developer stack.

Selected Compose output from the initial build:

~~~text
Network cerwl63clean_default Created
Volume cerwl63clean_campus-db Created
Container cerwl63clean-postgres-1 Created
Container cerwl63clean-backend-1 Created
Container cerwl63clean-frontend-1 Created
Container cerwl63clean-postgres-1 Healthy
Container cerwl63clean-backend-1 Healthy
Container cerwl63clean-frontend-1 Healthy
~~~

| Stage (UTC) | Build | Health | Web | Login | Successful Flyway entries | Student registrations |
|---|---|---|---|---|---|---|
| Install 13:31:28 | [04d1dd2](https://github.com/begumsezer/campusevent/commit/04d1dd2617e98b65493a24fa1f7a3ce170bdeb49) | UP | 200 | Student login passed | 5 | 1-CONFIRMED,5-CONFIRMED |
| Upgrade 13:31:48 | [5fc9aa1](https://github.com/begumsezer/campusevent/commit/5fc9aa1fa2c0088ccc69f1d64c401f5415f121ee) | UP | 200 | Student login passed | 5 | 1-CONFIRMED,5-CONFIRMED |
| Rollback 13:32:07 | [04d1dd2](https://github.com/begumsezer/campusevent/commit/04d1dd2617e98b65493a24fa1f7a3ce170bdeb49) | UP | 200 | Student login passed | 5 | 1-CONFIRMED,5-CONFIRMED |

## Recovery check

The rollback timer ran from the start of scripts/rollback.ps1 until http://127.0.0.1:18128/health returned UP. The [proxy](../../frontend/nginx.conf) forwards the probe to /actuator/health. Elapsed time was **18.22 seconds** against the 600-second limit. The restored backend and frontend image IDs match the installed pair. The candidate used different images. The PostgreSQL container ID and two visible registration records matched in all three probes. This exercises application rollback with the same schema.

To repeat on a host with the two ports free, start in an empty directory with Docker Desktop running. Use a fresh project name for each run. Keep the volume between stages.

~~~powershell
git clone --branch v0.2.0 --single-branch https://github.com/begumsezer/campusevent.git checkpoint
cd checkpoint
Copy-Item .env.example .env
$env:APP_PORT = '18128'
$env:POSTGRES_PORT = '15463'
$env:BACKEND_IMAGE = 'campusevent-backend:s63-v020'
$env:FRONTEND_IMAGE = 'campusevent-frontend:s63-v020'
docker compose -p cerwl63clean up -d --build --wait --wait-timeout 300
Invoke-RestMethod http://127.0.0.1:18128/health
git fetch origin 5fc9aa1fa2c0088ccc69f1d64c401f5415f121ee
git switch --detach 5fc9aa1fa2c0088ccc69f1d64c401f5415f121ee
$env:BACKEND_IMAGE = 'campusevent-backend:s63-candidate'
$env:FRONTEND_IMAGE = 'campusevent-frontend:s63-candidate'
docker compose -p cerwl63clean build
docker compose -p cerwl63clean up -d --no-build --wait --wait-timeout 160
git switch --detach v0.2.0
./scripts/rollback.ps1 -BackendImage campusevent-backend:s63-v020 -FrontendImage campusevent-frontend:s63-v020 -Project cerwl63clean -HealthUrl http://127.0.0.1:18128/health
~~~

At each step, open the frontend, sign in with the README student account and compare My Registrations. Record the time, health, migrations, image IDs and persistent records. The timer excludes building images and the subsequent manual checks.

## Independent installation

Recorded on 28 Dec 2026 from the participant's written record. The participant stated that she took no part in developing the project and had not looked at it before. The record has not been checked against screenshots or terminal output yet. Docker and Compose versions were not stated, and no screenshots are attached to this record.

| Participant alias | Date / OS | Docker / Compose | Revision | Time to UP | Health and sign-in evidence | Assistance / blockers |
|---|---|---|---|---|---|---|
| Selen V. (outside the project team) | 27 Dec 2026, started 20:15 (local time) / Windows 11 23H2 | Docker Desktop, version not stated; Compose not stated; Java not needed | Tag `v0.2.0`, cloned with `git clone` and `git checkout v0.2.0`, followed the README | 24 minutes (20:15 to 20:39, application open in the browser) | Application reachable, student demo account signed in, event registration test showed the registration as confirmed. No screenshots attached | No help from the team. During the first `docker compose up` the image download was interrupted by the participant's internet connection. She re-ran the command and it completed. She found no other blockers |

Participant's remark: the README was enough to install the application. The README does not say that the first start downloads images and can take a while.

[Existing k6 results](B2-evidence.md#local-results) describe a separate performance run.
