package io.github.carlosolles.vinylshop;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.repository.RecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Smoke test of the application wiring: the Spring context starts and the
 * operational endpoints every later layer relies on are reachable.
 *
 * <p><b>Layer:</b> integration (full Spring context, MockMvc instead of a real port).
 *
 * <p><b>Risk covered:</b> a broken configuration or dependency that stops the
 * context from starting; {@code /actuator/health} not exposed (Compose, CI and
 * Render use it as the liveness check); springdoc not serving {@code /v3/api-docs}
 * or Swagger UI (the OpenAPI checks of Tasks 23 and 30 read that spec).
 *
 * <p><b>Why this layer:</b> exposure of these endpoints is decided by
 * auto-configuration and {@code application.yml}, so only a real context shows it;
 * MockMvc goes through the real DispatcherServlet, which is enough without a port.
 *
 * <p><b>Real vs mocked:</b> everything is real except the database: the datasource
 * and JPA auto-configurations are excluded so this test needs no running database
 * (Flyway's auto-configuration then backs off too, having no DataSource), and H2
 * is ruled out (ADR 0001). The repositories the services need are Mockito mocks
 * that no test here calls. {@link ApplicationIntegrationTest} starts the context
 * against a real PostgreSQL in Testcontainers and covers the migrations and the
 * database part of health.
 */
@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationSmokeTest {

    // With the datasource and JPA excluded, Spring Data creates no repositories, but
    // the services that need them still start (Task 17). A mock stands in so the
    // context starts; no test here reaches it. Each new repository goes here too, in
    // both this class and the other database-free context test, so they keep
    // sharing one cached context.
    @MockitoBean
    private RecordRepository unusedRecordRepository;

    @Autowired
    private MockMvcTester mvc;

    @Test
    void healthEndpointReportsUp() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UP");
    }

    @Test
    void onlyTheHealthEndpointIsExposed() {
        // A public instance must not leak environment variables or bean details;
        // a broad "include: *" would expose /actuator/env with the datasource settings.
        assertThat(mvc.get().uri("/actuator/env")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.get().uri("/actuator/beans")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void openApiSpecIsServed() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .bodyJson()
                .extractingPath("$.openapi")
                .asString()
                .startsWith("3.");
    }

    @Test
    void swaggerUiIsServed() {
        // /swagger-ui.html only redirects; follow it to prove the UI page itself is there.
        assertThat(mvc.get().uri("/swagger-ui.html"))
                .hasStatus3xxRedirection()
                .redirectedUrl()
                .contains("/swagger-ui/index.html");
        assertThat(mvc.get().uri("/swagger-ui/index.html"))
                .hasStatusOk()
                .bodyText()
                .contains("Swagger UI");
    }
}
