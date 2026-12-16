package io.github.carlosolles.vinylshop.apitests;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

import io.github.carlosolles.vinylshop.apitests.support.ApiConfig;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Smoke check that the running app serves the three shop pages over HTTP, and
 * nothing else (multi-page frontend without a catch-all fallback, ADR 0005).
 *
 * <p><b>Layer:</b> API end-to-end (REST Assured over real HTTP against a running app).
 *
 * <p><b>Risk covered:</b> an image or deployment that is healthy but shows no shop:
 * a Dockerfile or build change that drops {@code static/} from the jar, a page
 * missing from the packaged build, a proxy or base-path change in front of the
 * app, or a catch-all fallback that answers unknown paths with a page instead of
 * a 404. {@link HealthSmokeTest} stays green in all of these cases.
 *
 * <p><b>Why this layer:</b> {@code StaticFrontendTest} in {@code :app} checks the
 * same pages with MockMvc inside a Spring context built from the test classpath,
 * so it never sees the jar that actually ships, the container it runs in or the
 * network in front of it. Only a request to the packaged app, started the way
 * Compose and Render start it, does. Status, content type and the page
 * {@code <title>} are enough to tell which page came back; whether the pages
 * render and behave is for Playwright (Tasks 31 and 32), not for this check.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The app and the network are
 * whatever the base URL points at ({@link ApiConfig}).
 */
@Tag("smoke")
class FrontendPagesSmokeTest {

    // "/" is checked as a path of its own: it reaches index.html through Spring
    // Boot's welcome page, which a request to /index.html alone would not cover.
    @ParameterizedTest(name = "{0} serves {1}")
    @CsvSource(textBlock = """
            /,            Catalogue | Vinyl Shop
            /record.html, Record | Vinyl Shop
            /cart.html,   Cart | Vinyl Shop
            """)
    void pageIsServedAsHtml(String path, String title) {
        given()
                .spec(ApiConfig.requestSpec())
        .when()
                .get(path)
        .then()
                .statusCode(200)
                .contentType(ContentType.HTML)
                .body(containsString("<title>" + title + "</title>"));
    }

    @Test
    void unknownPageIsNotFound() {
        // A SPA-style fallback would answer 200 with index.html here (ADR 0005).
        given()
                .spec(ApiConfig.requestSpec())
        .when()
                .get("/does-not-exist.html")
        .then()
                .statusCode(404);
    }
}
