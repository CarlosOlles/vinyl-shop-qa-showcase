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
 * The built frontend is packaged into the app and served as plain static files
 * (single deployable, ADR 0003; multi-page, no SPA fallback, ADR 0005).
 *
 * <p><b>Layer:</b> integration (full Spring context, MockMvc instead of a real port).
 *
 * <p><b>Risk covered:</b> the Gradle build stops copying the Vite output into
 * {@code static/} (the jar would start and pass health checks but show no shop);
 * a page missing from the Vite inputs; {@code /} no longer resolving to the
 * catalogue; a catch-all fallback being added that answers unknown paths with a
 * page instead of a 404.
 *
 * <p><b>Why this layer:</b> what is served depends on the resources on the
 * classpath and on Spring Boot's static-resource and welcome-page
 * auto-configuration, so only a real context shows it. The test classpath holds
 * the same processed resources as the jar, because {@code processResources} pulls
 * in the frontend build. Whether the pages render is for Playwright (Task 31).
 *
 * <p><b>Real vs mocked:</b> everything is real except the database, excluded as in
 * {@link ApplicationSmokeTest}, since serving files never touches it; the repositories the services need are
 * Mockito mocks that no test here calls.
 */
@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaticFrontendTest {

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
    void rootServesTheCataloguePage() {
        // Spring Boot's welcome page: "/" forwards to static/index.html. MockMvc does
        // not follow forwards, so the forward target is checked, then the file itself.
        assertThat(mvc.get().uri("/")).hasStatusOk().hasForwardedUrl("index.html");
        assertThat(mvc.get().uri("/index.html"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_HTML)
                .bodyText()
                .contains("<title>Catalogue | Vinyl Shop</title>");
    }

    @Test
    void recordPageIsServed() {
        assertThat(mvc.get().uri("/record.html"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_HTML)
                .bodyText()
                .contains("Vinyl Shop");
    }

    @Test
    void cartPageIsServed() {
        assertThat(mvc.get().uri("/cart.html"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_HTML)
                .bodyText()
                .contains("<title>Cart | Vinyl Shop</title>");
    }

    @Test
    void pagesReferenceBuiltAssetsNotTypeScriptSources() {
        // The source index.html points at /src/pages/catalogue.ts, which only the
        // Vite dev server understands. Finding it here would mean the unbuilt file
        // was packaged and the page would load no script in production.
        assertThat(mvc.get().uri("/index.html"))
                .bodyText()
                .doesNotContain("/src/pages/")
                .contains("/assets/");
    }

    @Test
    void unknownPathIsNotFoundInsteadOfFallingBackToAPage() {
        // Edge case for ADR 0005: there is no SPA fallback, so a mistyped URL must be
        // a 404, never the catalogue page answered with 200.
        assertThat(mvc.get().uri("/no-such-page.html")).hasStatus(HttpStatus.NOT_FOUND);
    }
}
