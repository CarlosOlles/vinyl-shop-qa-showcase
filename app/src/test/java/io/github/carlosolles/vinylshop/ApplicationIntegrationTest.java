package io.github.carlosolles.vinylshop;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Context test against a real database: the whole application starts on a
 * PostgreSQL container, Flyway builds the schema and health reports the database
 * as {@code UP}.
 *
 * <p><b>Layer:</b> integration (full Spring context, real PostgreSQL in
 * Testcontainers, MockMvc instead of a real port).
 *
 * <p><b>Risk covered:</b> a migration that does not apply on PostgreSQL (broken
 * SQL, a missing extension, a misnamed file), datasource or Flyway wiring that
 * only fails against a real database, and a health check that stays {@code UP}
 * while the database is unreachable. {@code ApplicationSmokeTest} and
 * {@code StaticFrontendTest} start on the same container but assert nothing
 * about the database.
 *
 * <p><b>Why this layer:</b> migrations, extensions and the health of the
 * connection pool only exist with a running database engine; an in-memory
 * substitute would not have {@code unaccent} (ADR 0001).
 *
 * <p><b>Real vs mocked:</b> everything is real: the Spring context, Flyway, the
 * migrations from {@code src/main/resources/db/migration} and PostgreSQL from the
 * same image as Docker Compose ({@link PostgresTestcontainer}). Nothing is mocked.
 *
 * <p>Decision: ADR 0001, {@code docs/adr/0001-testcontainers-instead-of-h2.md}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class ApplicationIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void healthReportsTheDatabaseUp() {
        // The overall status alone would also be UP if the db indicator were
        // missing, so assert on the database component itself (the test profile
        // shows details).
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.status").isEqualTo("UP");
                    json.assertThat().extractingPath("$.components.db.status").isEqualTo("UP");
                    json.assertThat().extractingPath("$.components.db.details.database")
                            .isEqualTo("PostgreSQL");
                });
    }

    @Test
    void flywayAppliedTheBaselineMigration() {
        Map<String, Object> baseline = jdbc.queryForMap(
                "SELECT script, success FROM flyway_schema_history WHERE version = '1'");

        assertThat(baseline)
                .containsEntry("script", "V1__baseline.sql")
                .containsEntry("success", true);
    }

    @Test
    void unaccentExtensionIsInstalledAndWorks() {
        // Checking pg_extension alone would pass even if the function were not
        // callable by the app's role; calling it proves the search (Task 20) can use it.
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM pg_extension WHERE extname = 'unaccent'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT unaccent('Camarón')", String.class))
                .isEqualTo("Camaron");
    }

    @Test
    void runsOnThePinnedPostgresVersion() {
        // Guards against the container silently using a different server than
        // Compose and production (e.g. a moving tag): the version comes from the
        // running server, not from the image string.
        // The variant suffix (-alpine) is optional in a tag and the server never
        // reports it, so only the part before it can be compared.
        String tag = PostgresTestcontainer.IMAGE.substring("postgres:".length());
        String expectedVersion = tag.split("-")[0];

        assertThat(jdbc.queryForObject("SHOW server_version", String.class))
                .startsWith(expectedVersion);
    }
}
