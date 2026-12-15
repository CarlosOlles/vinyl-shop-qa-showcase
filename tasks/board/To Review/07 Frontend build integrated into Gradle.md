# Task 07: Frontend build integrated into Gradle

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Gradle builds the frontend and packages it inside the Spring Boot jar, so one command produces the single deployable described in the plan (one service, no CORS).

**Acceptance criteria:**
- [ ] Gradle runs `npm ci`, the frontend unit tests (`npm test`, not the Pact suite, which belongs to `contractTest` in Task 29) and `npm run build` (node-gradle plugin or equivalent, Node version from `.nvmrc`).
- [ ] Built assets are copied into the jar's `static/` resources at build time (generated output, not committed to `src/`).
- [ ] Spring Boot serves `/` (`index.html`), `/record.html` and `/cart.html` as plain static files; no SPA fallback is needed (D10, ADR 0005).

**Verification:**
- [ ] Build succeeds: `./gradlew :app:bootJar`
- [ ] `jar tf app/build/libs/*.jar | grep -E 'static/(index|record|cart).html'` finds the three files.
- [ ] Manual check: `java -jar` + Compose DB → `http://localhost:8080/` and `http://localhost:8080/cart.html` show the frontend, also after a reload.

**Dependencies:** 03, 06, C1

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

**Estimated scope:** Small
