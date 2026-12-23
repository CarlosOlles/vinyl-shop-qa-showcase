# Task 57: The app says which commit it runs

**Priority:** HIGH

[tag:phase-2] [tag:backend] [tag:ci] [tag:S]

**Description:** During a deploy, Render keeps sending traffic to the old version until the new one passes its [health check](https://render.com/docs/health-checks). A smoke test started too early would test the old version and pass. The app therefore has to say which commit it was built from, so the deploy (Task 60) can wait for the right one. Today only `/actuator/health` is exposed, on purpose.

**Acceptance criteria:**
- [ ] `GET /actuator/info` returns the full commit SHA of the running build. An image or a local run without that value answers "unknown" and still starts.
- [ ] Nothing else becomes public: the response holds only the commit, and `/actuator/env` and `/actuator/beans` still answer 404.
- [ ] The value is given when the image is built, not by hand on the server, so it cannot differ from the code inside.

**Verification:**
- [ ] A test at the lowest layer that can catch it covers the value, the "unknown" case and the endpoints that stay closed, and was seen failing first.
- [ ] `./gradlew :app:test openApiCheck` passes, and `docs/openapi.yaml` does not change.
- [ ] The Compose stack, built with a commit, returns that commit.

**Dependencies:** C6

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/resources/application.yml`, `app/src/test/java/.../ApplicationSmokeTest.java`
- `Dockerfile`
- `app/README.md` (endpoints and variables)

**Estimated scope:** Small
