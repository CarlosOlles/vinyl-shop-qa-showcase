/**
 * Persistence layer: Spring Data JPA repositories over PostgreSQL.
 *
 * <p>Only services use repositories. Queries are tested against a real PostgreSQL
 * in Testcontainers, never H2 (ADR 0001), because search relies on
 * PostgreSQL-only features such as {@code unaccent}.
 */
package io.github.carlosolles.vinylshop.repository;
