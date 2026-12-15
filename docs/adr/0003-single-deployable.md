# ADR 0003: Single deployable: Spring Boot serves the frontend

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** plan sections 1 and 2, D1, [ADR 0005](0005-multi-page-frontend.md), Tasks 07, 08

## Context

The shop has a framework-free TypeScript frontend (D1) and a Spring Boot REST API. Both must be deployed to a free hosting plan (Render), run locally with Docker Compose and run in CI for the E2E suites. Free plans offer one small web service; a second service doubles the sleeping instances, the configuration and the moving parts.

Serving the frontend from a different origin than the API also requires CORS configuration, which adds a class of environment-specific failures unrelated to the product.

## Decision

Build one deployable: Gradle builds the frontend with Vite and copies the output into the Spring Boot application's static resources (`app/src/main/resources/static/`). One container image serves both the static pages and the REST API under `/api`, from the same origin. The same image is used locally, in CI and on Render.

The frontend and the API remain separate modules with separate tests, and they are bound only by the contract ([ADR 0004](0004-pact-in-addition-to-openapi-checks.md)), not by being deployed together.

## Alternatives considered

- **Separate frontend hosting (static host or CDN) plus an API service.** Common in production, but needs CORS, two deployments and two URLs per environment. Rejected for this project's scale and hosting budget.
- **A Node server in front of the API.** Adds a runtime and a hop with no product benefit. Rejected.

## Consequences

- One deployment, one URL, no CORS configuration.
- E2E tests run against a single application started by Docker Compose or Testcontainers.
- The frontend build is part of the Gradle build, so a frontend failure fails the application build; the Node toolchain is required to build the image.
- Frontend and backend release together. Independent release cadence is not needed here; the contract tests keep the boundary honest anyway.

## Implementation note (Task 07)

The Vite output is copied into the jar's `static/` classpath folder by `processResources` at build time (`app/build/resources/main/static/`), not into `app/src/main/resources/static/`: generated files are never written to, or committed under, `src/`. Gradle downloads the exact Node version in `frontend/.nvmrc` through the node-gradle plugin, so building the jar needs only a JDK. See `app/build.gradle.kts`.
