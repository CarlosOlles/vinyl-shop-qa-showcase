package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code PUT /api/carts/{id}/items/{recordId}}. Same validation choices as
 * {@link AddCartItemRequest}.
 */
@Schema(name = "ChangeCartItemQuantity", description = "The new quantity of a record in the cart.")
public record ChangeCartItemQuantityRequest(
        @Schema(requiredMode = REQUIRED, description = "Copies the cart should hold; replaces the old quantity.",
                example = "4")
        @NotNull(message = "must not be null")
        @Min(value = 1, message = "must be greater than or equal to 1")
        Integer quantity) {}
