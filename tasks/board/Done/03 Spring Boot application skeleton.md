# Task 03: Spring Boot application skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Minimal Spring Boot service in `app/` with Actuator health and springdoc OpenAPI enabled, layered package structure (`controller` → `service` → `repository`, plus `domain`) ready for the v1 features.

**Acceptance criteria:**
- [x] Application class and `application.yml` with `local` and `test` profiles; datasource settings come from environment variables, never hard-coded secrets.
- [x] `/actuator/health` exposed; `/v3/api-docs` and Swagger UI available.
- [x] JVM memory settings for the free hosting plan documented (not applied yet).

**Verification:**
- [x] Build succeeds: `./gradlew :app:build`
- [ ] Manual check: app starts locally once Task 04 provides a database. (Deferred to Task 04, as worded: no database exists yet.)

**Dependencies:** 02

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `app/src/main/java/.../VinylShopApplication.java`
- `app/src/main/resources/application.yml`

**Estimated scope:** Small

## Handoff (round 1, worker)

**Summary.** Spring Boot 4.2 applied to `:app` (Boot plugin and dependency-management plugin from the catalog). `VinylShopApplication` in `io.github.carlosolles.vinylshop`, with `controller`, `service`, `repository` and `domain` packages, each with a `package-info.java` stating the layer rules. Dependencies: `spring-boot-starter-webmvc` (Boot 4 name of starter-web), `-actuator`, `-data-jpa`, springdoc `starter-webmvc-ui`, the PostgreSQL driver (runtime only); tests use `spring-boot-starter-webmvc-test`. Boot-managed libraries were added to `gradle/libs.versions.toml` without versions (the BOM decides), as the catalog's own rule says.

**Configuration** (`app/src/main/resources/application.yml`):
- Defaults = production: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` required with no fallbacks; health `show-details: never`; only `health` exposed over HTTP; `ddl-auto: validate` (Flyway owns the schema); `open-in-view: false`.
- `local`: `DB_URL` defaults to `jdbc:postgresql://localhost:5432/vinyl_shop`; health details shown.
- `test`: no banner; health details shown.
- springdoc paths stated explicitly (`/v3/api-docs`, `/swagger-ui.html`); `openapi_3_0` left to Task 23, as the catalog comment says.

**Files changed:** `app/build.gradle.kts`, `gradle/libs.versions.toml`, `CLAUDE.md` (Commands only), new `app/README.md`, `app/src/main/java/io/github/carlosolles/vinylshop/VinylShopApplication.java`, `.../{controller,service,repository,domain}/package-info.java`, `app/src/main/resources/application.yml`, `app/src/test/java/io/github/carlosolles/vinylshop/ApplicationSmokeTest.java`, `.../ApplicationConfigTest.java`, this card.

**Tests.** `./gradlew :app:build` and `./gradlew build`: BUILD SUCCESSFUL; 6/6 passed, 0 skipped (ApplicationConfigTest 2, ApplicationSmokeTest 4).
- `ApplicationSmokeTest` (full context + `MockMvcTester`): `/actuator/health` is UP; `/actuator/env` and `/actuator/beans` return 404; `/v3/api-docs` serves OpenAPI 3.x JSON; `/swagger-ui.html` redirects to `/swagger-ui/index.html`, which serves Swagger UI. The DataSource and Hibernate JPA auto-configurations are excluded in this test only, because no database exists before Task 04 and H2 is ruled out (ADR 0001); the header says so and points to Task 05 for the Testcontainers context test.
- `ApplicationConfigTest` (unit, Spring's own YAML loader over the real file): every `*.username` / `*.password` in every profile document must be a bare `${VAR}` with no default; datasource URLs must be placeholders and carry no credentials. Both tests also assert they checked at least one value, so renamed keys cannot make them pass vacuously.
- Fault injection (reverted afterwards): `password: ${DB_PASSWORD:hunter2}` plus `include: "*"` made 2 tests fail, as expected.

**Manual check** (app starts against a database): not done; by the card's own wording it waits for Task 04.

**Skills used:** source-driven-development (artifact names checked against the Maven Central POMs for 4.2.0, Boot 4 auto-configuration class names read from the 4.2.0 jars' `AutoConfiguration.imports`, Render free-plan limits read from render.com/pricing); test-driven-development (fault injection to prove the guards fail).

**Decisions.**
- Base package `io.github.carlosolles.vinylshop` (GitHub-owned namespace convention).
- Environment variable names `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Task 04 should map its `.env` / Compose values onto these; `bootRun` does not read `.env` by itself.
- No ADR: `docs/adr/` is outside this task's owned paths, and these are configuration conventions documented in `app/README.md`. The reviewer may ask for one if the env-var contract is considered a decision.

**Documentation.** New `app/README.md`: layout, profiles, environment variables, endpoints, how to run, and JVM memory settings for Render's free plan (512 MB, less than one CPU): `-XX:MaxRAMPercentage=75`, `-XX:+UseSerialGC`, `-XX:MaxMetaspaceSize=128m`, `-Xss512k`, optional `-XX:TieredStopAtLevel=1`, to be applied in Task 08 through `JAVA_TOOL_OPTIONS`. `CLAUDE.md` Commands: `:app:test` and `:app:bootRun` with the `local` profile. Root README not touched (not owned); it could link `app/README.md` later.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/7

**Remaining issues.** Manual startup check waits for Task 04. Task 05 should add the real-database context test (health including the `db` component).

## Review (round 1, reviewer): APPROVED

**Scope checked.** PR #7 diff against `main` (`git diff main...HEAD`): only `CLAUDE.md` (Commands section), `app/**`, `gradle/libs.versions.toml` and this card. Nothing outside the owned paths; no secrets in the diff.

**Verification run by the reviewer.** `./gradlew build --rerun-tasks` with Temurin 25.0.5.1: BUILD SUCCESSFUL; `:app:test` 6/6 passed, 0 skipped (ApplicationConfigTest 2, ApplicationSmokeTest 4). Manual startup against a database is deferred to Task 04, as the card says; accepted.

**Acceptance criteria.**
- Application class plus `application.yml` with `local` and `test` profiles: met. Credentials are bare `${DB_USERNAME}` / `${DB_PASSWORD}` in every document; only the `local` URL has a default, and it holds no secret. `ApplicationConfigTest` enforces this and cannot pass vacuously (minimum-count asserts).
- `/actuator/health`, `/v3/api-docs` and Swagger UI: met and covered by `ApplicationSmokeTest` through the real DispatcherServlet. Only `health` is exposed, and the test asserts `/actuator/env` and `/actuator/beans` return 404.
- JVM memory settings for the free plan: documented in `app/README.md` and not applied, as required. The flags and their reasons are sound.

**Five axes.**
- Correctness: Boot 4 artifact names (`starter-webmvc`, `starter-webmvc-test`) and the auto-configuration class names in the exclusion match Boot 4.2. The context starts, so the excluded class names resolve.
- Architecture: the layered packages with `package-info.java` rules match the plan. Boot-managed libraries have no version, as the catalog's own rule says. `open-in-view: false` and `ddl-auto: validate` are the right defaults with Flyway owning the schema.
- Security: secrets come only from the environment; Actuator exposure is minimal; health details are `never` by default. Keeping Swagger UI public is a deliberate choice for the showcase and is commented.
- Performance: nothing relevant at this stage.
- Docs: `app/README.md` covers layout, profiles, env vars, endpoints, running and JVM memory. The CLAUDE.md Commands entries are accurate.

**Non-blocking findings.**
- Consider: no test asserts the production (no-profile) health `show-details: never`. The smoke test runs under `test`, which shows details on purpose. Task 05 or a later task could add a small no-profile check that `/actuator/health` has no `components`.
- Consider: the env-var contract (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) is a convention later tasks (04, 08, 10) depend on. A short ADR when Task 04 wires `.env`/Compose would make it binding. No ADR is needed for this task.
- FYI: with `DB_URL` unset outside `local`, startup fails with an unresolved-placeholder or driver error rather than a named "DB_URL missing" message. That is acceptable now.
- FYI: PR #6 also edits the CLAUDE.md Commands section; whichever lands second needs a trivial rebase there.
- FYI: Mockito's dynamic-agent warning on JDK 25 shows in the test output; Task 33 or the test setup can add `-XX:+EnableDynamicAgentLoading` or the Mockito agent configuration later.

**Verdict: APPROVED.** Merging is held for owner approval (orchestrator instruction).
