# Campus Event Registration & Waiting List

Campus Event helps university students find upcoming events, check seat availability,
and register. When an event is full, students can join its waiting list.

## Features

- Students can browse events, see remaining seats, and register or join the waiting list.
- Organizers can create, edit, and publish events.
- The B17 student dashboard adds registration history, queue position, cancellation,
  withdrawal, and notifications for promotions and cancellations.

The frontend uses React, TypeScript, and Vite. The backend uses Java 21,
Spring Boot, Spring Security with JWT, PostgreSQL, and Flyway.

## Run locally

Install Java 21, Node.js 22.12 or newer, and PostgreSQL. Use a fresh local
PostgreSQL database and a user that can create tables in it. The commands below
use PowerShell, with both terminals starting at the repository root.

### Backend

To use Docker for the local database, start Docker Desktop and run
`docker compose up -d --wait` from the repository root. The Compose database
listens on `127.0.0.1:55432`. Use
`DB_URL=jdbc:postgresql://localhost:55432/campusevents`, `DB_USER=campus`,
and `DB_PASSWORD=campus_dev` in `backend/.env` for this development database.

```powershell
cd backend
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

Edit `backend/.env` to match your database. Set `DB_URL`, `DB_USER`, and
`DB_PASSWORD`. Flyway creates the tables at startup. On a branch that contains
B17, enable the PostgreSQL-backed student flows and synthetic demo data:

```powershell
$env:SPRING_PROFILES_ACTIVE = "b17-db,dev"
.\mvnw.cmd spring-boot:run
```

The backend listens on port **8080**. On macOS or Linux, use
`SPRING_PROFILES_ACTIVE=b17-db,dev ./mvnw spring-boot:run`.

### Frontend

Open a second terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Open [http://localhost:5173](http://localhost:5173), or use the **Local** URL
printed by Vite if it selects another port. Vite forwards `/api` requests to
the backend on port 8080.

With the demo data loaded, sign in as `student1@example.com` with
`Password123!`. These credentials are for local synthetic data.

## Run tests

From `backend`, with the development database running:

```powershell
.\mvnw.cmd verify
```

On macOS or Linux use `./mvnw verify`. For the B17 PostgreSQL notification
tests, point the database settings to a disposable test database, set
`B17_POSTGRES_TESTS=true`, and run the `PromotionNotificationIntegrationTest`
suite. It inserts synthetic records.

From `frontend`:

```powershell
npm ci
npm run lint
npm test
npm run build
```

GitHub Actions runs the backend and frontend checks defined in
[the CI workflow](.github/workflows/ci.yml).

## Project evidence

- [Frontend TDD log](frontend/docs/tdd/registration-tdd.md)
- [Prototype stakeholder feedback](frontend/docs/stakeholder-feedback.md)
