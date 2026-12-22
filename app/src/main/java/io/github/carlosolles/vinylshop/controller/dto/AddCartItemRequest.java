package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code POST /api/carts/{id}/items}.
 *
 * <p>Wrapper types, so a missing field is a violation that names it rather than an
 * unreadable body. The messages are literal because the default ones are translated
 * into the request's language (docs/api-conventions.md, section 7).
 */
@Schema(name = "AddCartItem", description = "A record to put in the cart.")
public record AddCartItemRequest(
        @Schema(requiredMode = REQUIRED, description = "Id of a record in the catalogue.", example = "42")
        @NotNull(message = "must not be null")
        Long recordId,
        @Schema(requiredMode = REQUIRED, description = "Copies to add to the ones already in the cart.", example = "1")
        @NotNull(message = "must not be null")
        @Min(value = 1, message = "must be greater than or equal to 1")
        Integer quantity) {}
