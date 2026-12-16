package io.github.carlosolles.vinylshop.api.error;

import java.net.URI;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every exception that reaches Spring MVC into the API's common error
 * format: RFC 9457 Problem Details with {@code title}, {@code status},
 * {@code detail} and {@code instance} ({@code type} is left out, which RFC 9457
 * reads as {@code about:blank}; see docs/api-conventions.md).
 *
 * <p>Spring MVC's own exceptions (type mismatch, missing parameter, unreadable
 * body, unsupported method, unknown path...) are handled by
 * {@link ResponseEntityExceptionHandler}, which already answers with Problem
 * Details and the right 4xx status. This class adds the application's exceptions
 * and a catch-all, and finishes every body in {@link #createResponseEntity} so the
 * rules hold whichever handler built it.
 *
 * <p>Why Problem Details and the 5xx rule: ADR 0008 (docs/adr/0008-api-conventions.md).
 *
 * <p>Being a {@code ResponseEntityExceptionHandler} bean also makes Spring Boot's
 * own {@code ProblemDetailsExceptionHandler} back off, so there is exactly one
 * place that decides the error format.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * The only {@code detail} a 5xx response ever carries. Internal messages can
     * hold SQL, class names, file paths or configuration values; they go to the log,
     * never to the client.
     */
    public static final String SERVER_ERROR_DETAIL =
            "The server could not complete the request. Please try again later.";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException ex, WebRequest request) {
        return problem(ex, HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidRequestException.class)
    ResponseEntity<Object> handleInvalidRequest(InvalidRequestException ex, WebRequest request) {
        return problem(ex, HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    /**
     * Anything not handled above or by Spring MVC is a bug or an outage: a 500
     * whose body says nothing about the cause. The full exception is logged here,
     * because nothing else will log it once it has been turned into a response.
     */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Unhandled exception for {}", request.getDescription(false), ex);
        return problem(ex, HttpStatus.INTERNAL_SERVER_ERROR, SERVER_ERROR_DETAIL, request);
    }

    /**
     * The last step for every error response, including the ones built by
     * {@link ResponseEntityExceptionHandler}: hides the detail of any 5xx (a
     * {@code ResponseStatusException} or a Spring MVC 500 such as a missing path
     * variable can carry an internal message) and sets {@code instance} to the
     * request path, which Spring does not fill in.
     */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            if (statusCode.is5xxServerError()) {
                problem.setDetail(SERVER_ERROR_DETAIL);
            }
            if (problem.getInstance() == null) {
                problem.setInstance(requestPath(request));
            }
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private ResponseEntity<Object> problem(
            Exception ex, HttpStatus status, @Nullable String detail, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        // Goes through handleExceptionInternal like Spring MVC's own exceptions, so a
        // committed response is skipped and 5xx are recorded as observation errors.
        return handleExceptionInternal(ex, body, new HttpHeaders(), status, request);
    }

    private static @Nullable URI requestPath(WebRequest request) {
        if (request instanceof ServletWebRequest servletRequest) {
            try {
                // The raw (still percent-encoded) path, without the query string:
                // query values may hold user input that does not belong in an error body.
                return URI.create(servletRequest.getRequest().getRequestURI());
            } catch (IllegalArgumentException notAUri) {
                // Not expected (the servlet container rejects such request lines), and
                // instance is optional in RFC 9457: leave it out rather than fail
                // while answering an error.
                log.debug("Request path is not a valid URI; Problem Details sent without instance", notAUri);
            }
        }
        return null;
    }
}
