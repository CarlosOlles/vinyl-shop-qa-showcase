package io.github.carlosolles.vinylshop.apitests;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atlassian.oai.validator.restassured.OpenApiValidationFilter.OpenApiValidationException;
import io.github.carlosolles.vinylshop.apitests.support.OpenApiValidation;
import io.restassured.builder.ResponseBuilder;
import io.restassured.response.Response;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks the checker: the OpenAPI validation every API test relies on does fail
 * when a response breaks the contract.
 *
 * <p><b>Layer:</b> a test of the API suite's own support code. It runs with the
 * API E2E regression but sends nothing over the network.
 *
 * <p><b>Risk covered:</b> a validator that accepts everything. A wrong spec path,
 * a rule that ignores too much or a library upgrade could switch the validation
 * off, and every other test would stay green without checking the contract.
 *
 * <p><b>Why this layer:</b> a healthy app never sends a broken response, so the
 * flows against the running app cannot show that the validation would notice one.
 *
 * <p><b>Real vs mocked:</b> the validator, its rules and {@code docs/openapi.yaml}
 * are real. The API is not there: a REST Assured filter answers with a canned response.
 */
@Tag("regression")
class OpenApiValidationTest {

    private static final String JSON = "application/json";
    private static final String PROBLEM_JSON = "application/problem+json";
    private static final String CART_PATH = "/api/carts/3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44";
    private static final String EMPTY_CART = """
            {"id":"3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44","items":[],"subtotal":"0.00","discountCode":null,\
            "discountCodeExpired":false,"discount":"0.00","total":"0.00"}""";

    @Test
    void acceptsAResponseThatFollowsTheSpec() {
        assertThatCode(() -> get(CART_PATH, 200, JSON, EMPTY_CART)).doesNotThrowAnyException();
    }

    // Each case changes one thing in a valid cart. The message key says which rule caught
    // it, so a case cannot pass because of some other, accidental difference.
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            missing member           | ,"total":"0.00" | ``                         | schema.required
            member not in the spec   | "total":"0.00"  | "total":"0.00","tax":"1" | schema.additionalProperties
            money with one decimal   | "total":"0.00"  | "total":"0.0"            | schema.pattern
            money as a number        | "total":"0.00"  | "total":0.00             | schema.type
            list as null             | "items":[]      | "items":null             | schema.type
            """)
    void rejectsABodyThatBreaksTheSchema(String difference, String valid, String broken, String rule) {
        assertThat(EMPTY_CART).contains(valid);

        assertRejected(() -> get(CART_PATH, 200, JSON, EMPTY_CART.replace(valid, broken)), rule);
    }

    @Test
    void rejectsAStatusTheSpecDoesNotDocument() {
        assertRejected(
                () -> get(CART_PATH, 500, PROBLEM_JSON, "{\"status\":500}"), "validation.response.status.unknown");
    }

    @Test
    void rejectsAnErrorThatIsNotProblemJson() {
        assertRejected(
                () -> get(CART_PATH, 404, JSON, "{\"status\":404}"), "validation.response.contentType.notAllowed");
    }

    @Test
    void rejectsAPathTheSpecDoesNotHave() {
        assertRejected(() -> get("/api/cartz", 200, JSON, EMPTY_CART), "validation.request.path.missing");
    }

    @Test
    void acceptsAnInvalidRequestThatTheApiAnswersWith400() {
        // The error tests send invalid requests on purpose.
        assertThatCode(() -> get(
                        "/api/carts/not-a-uuid",
                        400,
                        PROBLEM_JSON,
                        "{\"title\":\"Bad Request\",\"status\":400,\"detail\":\"d\",\"instance\":\"/api/carts/not-a-uuid\"}"))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsABroken400EvenThoughTheRequestIsInvalidToo() {
        // The rule that tolerates the invalid request must not tolerate the response.
        assertRejected(
                () -> get("/api/carts/not-a-uuid", 400, PROBLEM_JSON, "{\"status\":\"400\"}"), "schema.type");
    }

    @Test
    void rejectsAnInvalidRequestThatTheApiAccepts() {
        assertRejected(() -> get("/api/carts/not-a-uuid", 200, JSON, EMPTY_CART), "validation.request.parameter");
    }

    private static void assertRejected(ThrowingCallable request, String rule) {
        assertThatThrownBy(request)
                .isInstanceOfSatisfying(OpenApiValidationException.class, failure ->
                        assertThat(failure.getValidationReport().getMessages())
                                .anySatisfy(message -> assertThat(message.getKey()).contains(rule)));
    }

    /** Sends a GET through the validation to a stand-in for the API that gives this answer. */
    private static Response get(String path, int status, String contentType, String body) {
        return given()
                .filter(OpenApiValidation.filter())
                // Runs after the validation filter and never calls next(), so nothing is sent.
                .filter((request, response, context) -> new ResponseBuilder()
                        .setStatusCode(status)
                        .setContentType(contentType)
                        .setBody(body)
                        .build())
                .get(path);
    }
}
