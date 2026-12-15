package io.github.carlosolles.vinylshop.apitests.support;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.specification.RequestSpecification;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * Where the API under test lives and how every request to it starts.
 *
 * <p>The same suite runs against the Compose stack (locally and in CI) and against
 * the deployed app after a release, so the base URL is never hard-coded in a test.
 * It is resolved in this order:
 * <ol>
 *   <li>system property {@value #BASE_URL_PROPERTY} (from Gradle:
 *       {@code ./gradlew :api-tests:apiSmokeTest -Dapi.baseUrl=https://...});</li>
 *   <li>environment variable {@value #BASE_URL_ENV} (CI jobs and IDE run configs);</li>
 *   <li>{@value #DEFAULT_BASE_URL}, the app port of {@code docker compose up}.</li>
 * </ol>
 */
public final class ApiConfig {

    public static final String BASE_URL_PROPERTY = "api.baseUrl";
    public static final String BASE_URL_ENV = "API_BASE_URL";
    public static final String DEFAULT_BASE_URL = "http://localhost:8080";

    private ApiConfig() {
    }

    /** The resolved base URL, without a trailing slash so paths can start with one. */
    public static String baseUrl() {
        String configured = firstNonBlank(System.getProperty(BASE_URL_PROPERTY), System.getenv(BASE_URL_ENV));
        String url = configured == null ? DEFAULT_BASE_URL : configured.strip();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        // Fail on a typo before any request is sent, naming the setting to fix,
        // instead of surfacing as an obscure connection error in every test.
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw invalidBaseUrl(url, e);
        }
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) || uri.getHost() == null) {
            throw invalidBaseUrl(url, null);
        }
        return url;
    }

    private static IllegalStateException invalidBaseUrl(String url, Throwable cause) {
        return new IllegalStateException("API base URL must be an absolute http(s) URL, got '" + url
                + "' (set -D" + BASE_URL_PROPERTY + " or " + BASE_URL_ENV + ")", cause);
    }

    /**
     * Request specification shared by every test: base URL plus, only when an
     * assertion fails, the full request and response in the log, so a CI failure
     * can be read without a rerun and a green run stays quiet.
     */
    public static RequestSpecification requestSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(baseUrl())
                .setConfig(RestAssuredConfig.config()
                        .logConfig(LogConfig.logConfig().enableLoggingOfRequestAndResponseIfValidationFails()))
                .build();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
