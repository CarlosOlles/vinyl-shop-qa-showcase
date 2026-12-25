/**
 * The API's common error format: every error response is an RFC 9457 Problem
 * Details document ({@code application/problem+json}), produced in one place.
 *
 * <p>{@link io.github.carlosolles.vinylshop.api.error.GlobalExceptionHandler}
 * turns exceptions into Problem Details. Services and controllers signal the
 * errors the API promises by throwing
 * {@link io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException}
 * (404) or {@link io.github.carlosolles.vinylshop.api.error.InvalidRequestException}
 * (400). A rule of the domain that refuses a change has its own exception there, such
 * as {@link io.github.carlosolles.vinylshop.domain.NotEnoughStockException} (409). None
 * of them carries HTTP types, so throwing them keeps the service layer free of Spring
 * MVC. Anything else becomes a 500 with a fixed message.
 *
 * <p>The rules (fields, statuses, what a {@code detail} may say) are in
 * {@code docs/api-conventions.md}; the Pact contracts and the OpenAPI baseline
 * freeze them, so change them only on purpose.
 */
package io.github.carlosolles.vinylshop.api.error;
