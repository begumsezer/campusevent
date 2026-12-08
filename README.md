# Campus Event Registration & Waiting List

## B17 with PostgreSQL

Set `DB_URL`, `DB_USER`, and `DB_PASSWORD` for a development PostgreSQL database.
Start the backend with `SPRING_PROFILES_ACTIVE=b17-db`. Add `dev` to the active
profiles to load the repository's development seed data. Start the frontend
with `npm run dev` from the frontend directory.

To run the PostgreSQL notification integration tests, set
`B17_POSTGRES_TESTS=true` against a disposable test database and run
`./mvnw -Dtest=PromotionNotificationIntegrationTest test` from the backend
directory. The test inserts synthetic records.
