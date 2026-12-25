package io.github.carlosolles.vinylshop.domain;

/**
 * A code that was applied to a cart after its last valid day. The request is valid; the
 * state of the shop refuses it, so it is answered with 409 Problem Details (ADR 0011).
 *
 * <p>The message becomes the response's {@code detail}, which the page shows to the
 * shopper.
 */
public class DiscountCodeExpiredException extends RuntimeException {

    public DiscountCodeExpiredException(DiscountCode code) {
        super("Discount code " + code.getCode() + " has expired.");
    }
}
