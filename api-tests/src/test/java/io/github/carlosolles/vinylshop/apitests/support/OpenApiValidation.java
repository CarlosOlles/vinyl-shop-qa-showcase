package io.github.carlosolles.vinylshop.apitests.support;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import com.atlassian.oai.validator.whitelist.ValidationErrorsWhitelist;
import com.atlassian.oai.validator.whitelist.rule.WhitelistRule;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.Filter;
import io.restassured.specification.RequestSpecification;

/**
 * Validates every API answer against the published contract, {@code docs/openapi.yaml}
 * (on the test classpath as {@code openapi.yaml}, see {@code api-tests/build.gradle.kts}).
 *
 * <p>A test fails, before its own assertions run, when the answer has a status or
 * content type the operation does not document, or a body that breaks its schema:
 * a missing required member, a member the spec does not list, a wrong type, enum
 * value or format such as {@code "19.9"} for money.
 *
 * <p>Schema validation says nothing about values, and the spec's
 * {@code ProblemDetail} requires no member at all, so an empty error object is
 * valid: the tests check errors with {@link ProblemDetails} on top.
 */
public final class OpenApiValidation {

    private static final int BAD_REQUEST = 400;

    /**
     * Error tests send invalid requests on purpose, so what the spec says about the
     * request is ignored when the API rejected it with a 400. It still counts when
     * the API accepted the request: then the spec promises less than the API does.
     *
     * <p>Matches on the message key, not with the library's {@code isRequest()} rule:
     * that one is true for every message when, as here, request and response are
     * validated together, so it would also hide a broken 400 body. {@code operation}
     * is null for a path or method the spec does not have, which is never ignored.
     */
    private static final WhitelistRule INVALID_REQUEST_WAS_REJECTED =
            (message, operation, request, response) -> operation != null
                    && response != null
                    && response.getStatus() == BAD_REQUEST
                    && message.getKey().startsWith("validation.request.");

    // Stateless and slow to build (it parses the spec), so all tests share one.
    private static final Filter FILTER = new OpenApiValidationFilter(
            OpenApiInteractionValidator.createForSpecificationUrl("openapi.yaml")
                    .withWhitelist(ValidationErrorsWhitelist.create()
                            .withRule("invalid request rejected with 400", INVALID_REQUEST_WAS_REJECTED))
                    .build());

    private OpenApiValidation() {
    }

    /** The validation on its own; tests of the API use {@link #requestSpec()}. */
    public static Filter filter() {
        return FILTER;
    }

    /**
     * How every request to {@code /api} starts: {@link ApiConfig#requestSpec()} plus
     * the validation. Pages and Actuator are not in the spec, so their tests use
     * {@link ApiConfig#requestSpec()} directly.
     */
    public static RequestSpecification requestSpec() {
        return new RequestSpecBuilder()
                .addRequestSpecification(ApiConfig.requestSpec())
                .addFilter(FILTER)
                .build();
    }
}
