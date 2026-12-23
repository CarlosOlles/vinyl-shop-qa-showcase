# Task 59: Create the Neon database and the Render service

**Priority:** HIGH

[tag:phase-2] [tag:infra] [tag:human] [tag:M]

**Description:** The first deployment, started by hand: a free Neon PostgreSQL database and a free Render web service that runs the image of Task 58. The settings live in the repository (`render.yaml`), and only the secrets are typed into Render. The owner creates the accounts and enters every credential; the agent prepares the files and the exact steps, and checks the result from outside.

**Acceptance criteria:**
- [ ] `render.yaml` describes the service: the public image, the free plan, Frankfurt, `/actuator/health` as the health check, the port of the app, and the `DB_*` variables without their values (`sync: false`).
- [ ] `docs/deployment.md` explains how to repeat the setup from zero, and gives the free limits of both services with the date they were checked.
- [ ] The database is PostgreSQL 18 in the region nearest to the service. The app uses the direct connection, not the pooled one, because Flyway runs at startup, and the connection is encrypted.
- [ ] The public URL shows the shop with its catalogue, and Flyway has applied every migration.
- [ ] No credential is in the repository, a card, a pull request, a log or the chat.

**Verification:**
- [ ] `./gradlew :api-tests:apiSmokeTest` passes with `-Dapi.baseUrl` set to the public URL.
- [ ] `npm --prefix e2e run test:smoke` passes with `E2E_BASE_URL` set to the public URL.
- [ ] `render.yaml` is valid against [its schema](https://render.com/schema/render.yaml.json).

**Dependencies:** 57, 58

**Parent:** None

**Children:** None

**Files likely touched:**
- `render.yaml` (new)
- `docs/deployment.md` (new)
- `app/README.md` (link)

**Owner steps (stop with `NEEDS-OWNER` once the files are ready):** create the Neon account and project; create the Render account; create the service from `render.yaml`; enter `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` in Render. The agent never sees the values.

**Checked on 2026-12-23, check again:**
- [Render, free plan](https://render.com/docs/free): 750 hours a month, sleeps after 15 minutes without traffic, about one minute to wake up. The port expected by default is 10000 and the app listens on 8080.
- [Neon, free plan](https://neon.com/docs/introduction/plans): 1 GB, 100 CU-hours a month (400 hours at 0.25 CU), 5 GB of traffic, sleeps after 5 minutes.
- Render calls the health check every few seconds and it queries the database, so Neon stays awake while Render is awake. Nothing should ping the shop to keep it awake: a whole month would use up the Neon hours.
- Neon gives a `postgresql://user:password@host/...` address; the app needs a `jdbc:postgresql://host/...` one, with the user and the password apart ([ADR 0007](../../../docs/adr/0007-database-settings-from-db-env-vars.md)).

**Estimated scope:** Medium
