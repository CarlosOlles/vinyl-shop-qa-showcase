# Task 03: Spring Boot application skeleton

**Priority:** HIGH

[tag:phase-0] [tag:S]

**Description:** Minimal Spring Boot service in `app/` with Actuator health and springdoc OpenAPI enabled, layered package structure (`controller` → `service` → `repository`, plus `domain`) ready for the v1 features.

**Acceptance criteria:**
- [ ] Application class and `application.yml` with `local` and `test` profiles; datasource settings come from environment variables, never hard-coded secrets.
- [ ] `/actuator/health` exposed; `/v3/api-docs` and Swagger UI available.
- [ ] JVM memory settings for the free hosting plan documented (not applied yet).

**Verification:**
- [ ] Build succeeds: `./gradlew :app:build`
- [ ] Manual check: app starts locally once Task 04 provides a database.

**Dependencies:** 02

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `app/src/main/java/.../VinylShopApplication.java`
- `app/src/main/resources/application.yml`

**Estimated scope:** Small
