package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * Body of {@code POST /api/carts/{id}/discount-code}.
 *
 * <p>The code is normalised before it is validated, so one with only spaces counts as
 * empty, the spaces around it do not count for its length, and the service never sees what
 * was typed. The messages are literal for the reason in
 * {@link AddCartItemRequest}.
 */
@Schema(name = "ApplyDiscountCode", description = "The discount code to put in the cart.")
public record ApplyDiscountCodeRequest(
        @Schema(
                requiredMode = REQUIRED,
                description = "Capital letters and surrounding spaces do not matter. Only spaces counts as empty. "
                        + "At most 50 characters, without the surrounding spaces and in capital letters.",
                example = "VINYL10")
        // Also refuses null.
        // https://jakarta.ee/specifications/bean-validation/3.1/jakarta-validation-spec-3.1.html#builtinconstraints-notempty
        @NotEmpty(message = "must not be empty")
        // The length of the column (V5__create_discount_code.sql). Not @Size, for two reasons:
        // it counts some characters, such as emojis, as two, and PostgreSQL as one; and the
        // spec would get a maxLength, which also counts the spaces that the API ignores.
        // https://docs.hibernate.org/validator/9.1/api/org/hibernate/validator/constraints/CodePointLength.html
        // https://www.postgresql.org/docs/18/datatype-character.html
        @CodePointLength(max = 50, message = "must have at most 50 characters")
        String code) {

    public ApplyDiscountCodeRequest {
        code = code == null ? null : DiscountCode.normalise(code);
    }
}
