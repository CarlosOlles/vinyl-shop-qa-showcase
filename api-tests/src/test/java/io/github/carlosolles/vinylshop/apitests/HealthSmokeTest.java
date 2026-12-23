package io.github.carlosolles.vinylshop.apitests;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.github.carlosolles.vinylshop.apitests.support.ApiConfig;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Smoke check that the running app is up and can serve requests.
 *
 * <p><b>Layer:</b> API end-to-end (REST Assured over real HTTP against a running app).
 *
 * <p><b>Risk covered:</b> an environment that is not usable even though the build
 * passed: the container did not start, the app cannot reach its
 * database (the datasource health check makes the overall status DOWN, which
 * Actuator answers with 503), or {@code /actuator/health} is no longer exposed in
 * the default configuration. It is the first check of the PR smoke suite, so
 * every later API test can assume a live app.
 *
 * <p><b>Why this layer:</b> the in-process tests in {@code :app} already check the
 * endpoint inside a Spring context; only a request to the packaged app, started
 * the way Compose starts it, shows that the real environment works
 * (image, environment variables, network, real database).
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The app, its database and the
 * network are whatever the base URL points at ({@link ApiConfig}).
 */
@Tag("smoke")
class HealthSmokeTest {

    @Test
    void healthEndpointReportsUp() {
        given()
                .spec(ApiConfig.requestSpec())
        .when()
                .get("/actuator/health")
        .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }
}
