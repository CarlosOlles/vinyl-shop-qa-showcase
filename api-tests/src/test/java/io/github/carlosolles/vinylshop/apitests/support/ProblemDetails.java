package io.github.carlosolles.vinylshop.apitests.support;

import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.specification.ResponseSpecification;

/**
 * The error every endpoint answers with: RFC 9457 Problem Details with the four
 * members docs/api-conventions.md (section 7) promises. The spec's
 * {@code ProblemDetail} schema requires none of them, so {@link OpenApiValidation}
 * alone would accept {@code {}}.
 */
public final class ProblemDetails {

    private ProblemDetails() {
    }

    /** A 400 for a request to {@code path} (without its query string). */
    public static ResponseSpecification badRequest(String path) {
        return problem(400, "Bad Request", path);
    }

    /** A 404 for a request to {@code path}. */
    public static ResponseSpecification notFound(String path) {
        return problem(404, "Not Found", path);
    }

    /** A 409 for a valid request to {@code path} that the state of the shop refuses. */
    public static ResponseSpecification conflict(String path) {
        return problem(409, "Conflict", path);
    }

    private static ResponseSpecification problem(int status, String title, String path) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType("application/problem+json")
                .expectBody("title", equalTo(title))
                .expectBody("status", equalTo(status))
                // Only that there is a text: its wording is not part of the contract.
                .expectBody("detail", instanceOf(String.class))
                .expectBody("detail", not(blankOrNullString()))
                .expectBody("instance", equalTo(path))
                .build();
    }
}
