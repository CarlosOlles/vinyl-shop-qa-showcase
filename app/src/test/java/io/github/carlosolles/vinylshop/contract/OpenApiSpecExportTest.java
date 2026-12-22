package io.github.carlosolles.vinylshop.contract;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Writes the live OpenAPI spec to {@code app/build/openapi/openapi.yaml}, the input
 * of {@code openApiCheck} (compared with the committed {@code docs/openapi.yaml})
 * and of {@code updateOpenApiBaseline}.
 *
 * <p><b>Why a test generates the spec:</b> springdoc builds it from the running
 * application, and the application cannot start without PostgreSQL (datasource and
 * Flyway run at startup). The springdoc Gradle plugin starts it with
 * {@code bootRun}, which would need a database set up before the build. Here
 * Testcontainers provides it, so the build only needs Docker, as the integration
 * tests already do.
 *
 * <p><b>Layer:</b> contract, provider side (full Spring context, real PostgreSQL in
 * Testcontainers, MockMvc instead of a real port).
 *
 * <p><b>Risk covered:</b> on its own, only that the exported file is usable as a
 * baseline: OpenAPI 3.0 (openapi-diff reads nothing newer) and the same bytes on
 * every operating system. Breaking and undeclared API changes are caught by the
 * comparison that follows it.
 *
 * <p><b>Why this layer:</b> the spec only exists at runtime. MockMvc also keeps it
 * reproducible: the generated server URL is always {@code http://localhost}, with
 * no random port.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked.
 *
 * <p>Tagged {@code openapi}: {@code :app:test} excludes it and only the
 * {@code openApiExport} task runs it. Not {@code contract}, which is reserved for
 * the Pact provider verification (Task 29).
 */
@Tag("openapi")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class OpenApiSpecExportTest {

    /** Relative to the module directory, where Gradle runs the tests; also in app/build.gradle.kts. */
    private static final Path EXPORTED_SPEC = Path.of("build", "openapi", "openapi.yaml");

    @Autowired
    private MockMvcTester mvc;

    @Test
    void exportsTheLiveSpec() throws IOException {
        MvcTestResult response = mvc.get().uri("/v3/api-docs.yaml").exchange();

        assertThat(response).hasStatusOk();
        // Bytes, not getContentAsString(): that decodes with the response's charset,
        // which is not declared for YAML, and would garble non-ASCII text.
        byte[] spec = response.getResponse().getContentAsByteArray();
        assertThat(new String(spec, StandardCharsets.UTF_8))
                .containsPattern("(?m)^openapi: \"?3\\.0\\.")
                // A platform line separator would make the file differ between
                // Windows and the Linux CI runner.
                .doesNotContain("\r");

        Files.createDirectories(EXPORTED_SPEC.getParent());
        Files.write(EXPORTED_SPEC, spec);
    }
}
