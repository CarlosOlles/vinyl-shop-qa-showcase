package io.github.carlosolles.vinylshop.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The API's common error format (docs/api-conventions.md): every error status the
 * API promises answers with RFC 9457 Problem Details of the same shape, and a 500
 * never shows what went wrong inside.
 *
 * <p><b>Layer:</b> integration slice ({@code @WebMvcTest}: Spring MVC with the real
 * DispatcherServlet, message converters and {@link GlobalExceptionHandler}; no
 * services, repositories or database).
 *
 * <p><b>Risk covered:</b> an error body that differs between endpoints or between
 * error kinds (the frontend and the Pact contracts read {@code status} and
 * {@code detail}); a 500 that leaks an exception message, a stack trace or a class
 * name; a Spring MVC error (bad parameter, unreadable body, unknown path, wrong
 * method) that escapes the format; the wrong content type, which makes clients
 * parse the body as something else.
 *
 * <p><b>Why this layer:</b> the format is decided by exception resolution and JSON
 * serialisation inside Spring MVC, which a unit test of the handler would bypass;
 * a full {@code @SpringBootTest} would add a database and prove nothing more.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. {@link ProbeController}, a test-only
 * controller, throws each kind of error the real controllers can throw, including
 * kinds no real endpoint has yet (a validated request body). It is nested in this test class, which keeps
 * Spring Boot's component scan from picking it up in other tests (and from the
 * OpenAPI spec), so it is imported explicitly.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.ProbeController.class)
@Import(GlobalExceptionHandlerTest.ProbeController.class)
class GlobalExceptionHandlerTest {

    /** Stands in for anything internal: SQL, a password, a host name, a file path. */
    private static final String INTERNAL_SECRET = "jdbc:postgresql://db.internal:5432 password=hunter2";

    @Autowired
    private MockMvcTester mvc;

    @Test
    void missingResourceIsA404WithTheCommonShape() {
        MvcTestResult result = mvc.get().uri("/probe/records/42").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        // Strict: no field more and no field less than the conventions promise. No
        // "type": RFC 9457 reads an absent type as "about:blank", and Spring omits it.
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Not Found",
                  "status": 404,
                  "detail": "Record 42 was not found.",
                  "instance": "/probe/records/42"
                }
                """);
    }

    @Test
    void invalidRequestIsA400WithTheCommonShape() {
        MvcTestResult result = mvc.get().uri("/probe/years?yearFrom=1990&yearTo=1980").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        // instance is the path only: the query string carries user input.
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "yearFrom must not be greater than yearTo.",
                  "instance": "/probe/years"
                }
                """);
    }

    @Test
    void malformedPathIdentifierIsA400NamingTheParameter() {
        // The "Malformed record id" scenario of the record detail story (issue #9).
        MvcTestResult result = mvc.get().uri("/probe/records/abc").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertCommonShape(result, 400, "Bad Request", "/probe/records/abc");
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("'id'");
    }

    @Test
    void nonNumericQueryParameterIsA400NamingTheParameter() {
        // The "page abc" row of the pagination story (issue #8).
        MvcTestResult result = mvc.get().uri("/probe/page?page=abc").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertCommonShape(result, 400, "Bad Request", "/probe/page");
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("'page'");
    }

    @Test
    void missingRequiredParameterIsA400NamingTheParameter() {
        MvcTestResult result = mvc.get().uri("/probe/page").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertCommonShape(result, 400, "Bad Request", "/probe/page");
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("'page'");
    }

    @Test
    void unreadableJsonBodyIsA400WithoutTheParserMessage() {
        // The JSON parser's message quotes the input and names internal types; the
        // client only needs to know the body could not be read.
        MvcTestResult result = mvc.post().uri("/probe/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\": ")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertCommonShape(result, 400, "Bad Request", "/probe/items");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Failed to read request");
    }

    @Test
    void unknownPathIsA404WithTheCommonShape() {
        MvcTestResult result = mvc.get().uri("/api/no-such-endpoint").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertCommonShape(result, 404, "Not Found", "/api/no-such-endpoint");
    }

    @Test
    void unsupportedMethodIsA405WithTheAllowHeader() {
        MvcTestResult result = mvc.delete().uri("/probe/records/42").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.METHOD_NOT_ALLOWED)
                .hasHeader(HttpHeaders.ALLOW, "GET");
        assertCommonShape(result, 405, "Method Not Allowed", "/probe/records/42");
    }

    @Test
    void unexpectedExceptionIsA500ThatRevealsNothingInternal() {
        MvcTestResult result = mvc.get().uri("/probe/crash").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        // Strict equality also rules out Spring Boot's "trace", "exception",
        // "message" and "errors" fields.
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "%s",
                  "instance": "/probe/crash"
                }
                """.formatted(GlobalExceptionHandler.SERVER_ERROR_DETAIL));
        assertThat(result).bodyText()
                .doesNotContain("hunter2")
                .doesNotContain("IllegalStateException")
                .doesNotContain("ProbeController");
    }

    @Test
    void serverErrorBuiltBySpringItselfAlsoHidesItsDetail() {
        // Edge case: an ErrorResponseException (or ResponseStatusException) with a
        // 5xx status skips the catch-all, because Spring MVC's own handler takes it,
        // and its detail is whatever the code that threw it wrote.
        MvcTestResult result = mvc.get().uri("/probe/spring-server-error").exchange();

        assertThat(result).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        assertCommonShape(result, 503, "Service Unavailable", "/probe/spring-server-error");
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo(GlobalExceptionHandler.SERVER_ERROR_DETAIL);
        assertThat(result).bodyText().doesNotContain("hunter2");
    }

    @Test
    void constraintOnAParameterIsA400NamingTheParameterAndTheRule() {
        // HandlerMethodValidationException: Spring's own detail is the generic
        // "Validation failure" (Task 15 review, item 3).
        MvcTestResult result = mvc.get().uri("/probe/validated?size=0").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertCommonShape(result, 400, "Bad Request", "/probe/validated");
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("size must be greater than or equal to 1.");
    }

    @Test
    void constraintOnARenamedParameterNamesItAsTheClientSentIt() {
        // Edge case: the Java parameter is "max", the query parameter "limit"; the
        // client only knows "limit".
        MvcTestResult result = mvc.get().uri("/probe/validated?size=1&limit=500").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("limit must be less than or equal to 100.");
    }

    @Test
    void constraintOnABodyFieldIsA400NamingTheField() {
        // MethodArgumentNotValidException: Spring's own detail is the generic
        // "Invalid request content."
        MvcTestResult result = mvc.post().uri("/probe/validated-items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\": 0}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertCommonShape(result, 400, "Bad Request", "/probe/validated-items");
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("quantity must be greater than or equal to 1.");
    }

    @Test
    void validRequestsPassValidation() {
        assertThat(mvc.get().uri("/probe/validated?size=1&limit=100")).hasStatusOk();
        assertThat(mvc.post().uri("/probe/validated-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .hasStatusOk();
    }

    @Test
    void violationSentenceNamesTheSubjectAndEndsWithAFullStop() {
        // Unit-level edge cases of the sentence builder: a field error names the
        // field, not the object; a message that already ends with a full stop gets no
        // second one; a missing message still names the subject.
        assertThat(GlobalExceptionHandler.violation(
                        "item", new FieldError("item", "quantity", "must be positive")))
                .isEqualTo("quantity must be positive.");
        assertThat(GlobalExceptionHandler.violation(
                        "range", new ObjectError("range", "yearFrom must not be after yearTo.")))
                .isEqualTo("range yearFrom must not be after yearTo.");
        assertThat(GlobalExceptionHandler.violation("size", new ObjectError("size", null)))
                .isEqualTo("size is invalid.");
    }

    @Test
    void successfulResponsesAreLeftAlone() {
        // The handler must only shape errors, not wrap or alter normal responses.
        assertThat(mvc.get().uri("/probe/page?page=3"))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .bodyJson()
                .isStrictlyEqualTo("{\"page\": 3}");
    }

    /** The fields every error body has, whatever produced it. */
    private static void assertCommonShape(MvcTestResult result, int status, String title, String instance) {
        assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        // RFC 9457: an absent type means "about:blank"; Spring leaves it out.
        assertThat(result).bodyJson().doesNotHavePath("$.type");
        // Nothing beyond the common members (no "trace", "exception", "errors"...).
        assertThat(result).bodyJson().extractingPath("$").asMap()
                .containsOnlyKeys("title", "status", "detail", "instance");
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo(title);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(status);
        assertThat(result).bodyJson().extractingPath("$.instance").isEqualTo(instance);
        assertThat(result).bodyJson().extractingPath("$.detail").asString().isNotBlank();
    }

    /** Test-only endpoints that fail the way the real controllers will. */
    @RestController
    static class ProbeController {

        @GetMapping("/probe/records/{id}")
        String record(@PathVariable long id) {
            throw new ResourceNotFoundException("Record", id);
        }

        @GetMapping("/probe/years")
        String years(@RequestParam int yearFrom, @RequestParam int yearTo) {
            throw new InvalidRequestException("yearFrom must not be greater than yearTo.");
        }

        @GetMapping("/probe/page")
        PageProbe page(@RequestParam int page) {
            return new PageProbe(page);
        }

        @PostMapping("/probe/items")
        String addItem(@RequestBody ItemProbe item) {
            return "added " + item.quantity();
        }

        // Literal messages, as on the real controllers: the default message keys
        // would be translated into the request's Accept-Language.
        @GetMapping("/probe/validated")
        String validated(
                @RequestParam @Min(value = 1, message = "must be greater than or equal to 1") int size,
                @RequestParam(name = "limit", defaultValue = "1")
                        @Max(value = 100, message = "must be less than or equal to 100")
                        int max) {
            return "ok";
        }

        @PostMapping("/probe/validated-items")
        String addValidatedItem(@Valid @RequestBody ValidatedItemProbe item) {
            return "added " + item.quantity();
        }

        @GetMapping("/probe/crash")
        String crash() {
            throw new IllegalStateException("Connection refused: " + INTERNAL_SECRET);
        }

        @GetMapping("/probe/spring-server-error")
        String springServerError() {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.SERVICE_UNAVAILABLE, "Pool exhausted for " + INTERNAL_SECRET);
            throw new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE, problem, null);
        }
    }

    record PageProbe(int page) {
    }

    record ItemProbe(int quantity) {
    }

    record ValidatedItemProbe(@Min(value = 1, message = "must be greater than or equal to 1") int quantity) {
    }
}
