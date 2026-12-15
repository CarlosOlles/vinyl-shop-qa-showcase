# ADR 0006: Java 25 LTS instead of the latest non-LTS release

- **Status:** Accepted
- **Date:** 2026-12-15
- **Related:** D7, Tasks 02, 03, 08

## Context

The backend, the API tests and the build tooling run on the JVM. The toolchain depends on the Java version: Gradle, Spring Boot, Testcontainers, PIT, JaCoCo and the `eclipse-temurin` runtime image must all support it, and the CI runners and the container image must match.

Java ships a feature release every six months. Non-LTS releases (such as Java 27) receive updates only until the next release, six months later. LTS releases receive updates for years, and tool vendors prioritise their support.

## Decision

Use **Java 25**, the latest long-term-support release, for every JVM module, the Gradle toolchain, CI and the runtime image. The project moves to the next LTS release when it is out and the whole toolchain supports it.

## Alternatives considered

- **The latest non-LTS release.** Newest language features, but support ends within six months and some tools (bytecode-level tools like PIT and JaCoCo in particular) can lag behind it. Rejected.
- **An older LTS release (Java 21).** Widely supported, but older with no benefit for a new project. Rejected.

## Consequences

- Stable, supported runtime across build, CI and production, with security updates for years.
- Language features introduced after Java 25 are not available until the next LTS upgrade.
- The Gradle toolchain, the CI setup and the runtime image name the same Java version, so an upgrade is one deliberate change across all three.
