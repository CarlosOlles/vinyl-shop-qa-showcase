package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;

/**
 * Body of {@code POST /api/carts/{id}/discount-code}.
 *
 * <p>The code is normalised before it is validated, so one with only spaces counts as
 * empty and the service never sees what was typed. The message is literal for the reason in
 * {@link AddCartItemRequest}.
 */
@Schema(name = "ApplyDiscountCode", description = "The discount code to put in the cart.")
public record ApplyDiscountCodeRequest(
        @Schema(
                requiredMode = REQUIRED,
                description = "Capital letters and surrounding spaces do not matter. Only spaces counts as empty.",
                example = "VINYL10")
        // Also refuses null.
        // https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1.html#builtinconstraints-notempty
        @NotEmpty(message = "must not be empty")
        String code) {

    public ApplyDiscountCodeRequest {
        code = code == null ? null : DiscountCode.normalise(code);
    }
}
