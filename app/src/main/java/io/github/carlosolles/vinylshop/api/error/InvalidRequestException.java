package io.github.carlosolles.vinylshop.api.error;

/**
 * A request that is well-formed but breaks a rule about its values, which type
 * conversion and Bean Validation cannot check on their own (for example
 * {@code yearFrom} greater than {@code yearTo}). Answered with 400 Problem Details.
 *
 * <p>The message becomes the response's {@code detail}: it names the offending
 * parameter or field and says what a valid value looks like.
 */
public class InvalidRequestException extends RuntimeException {

    /**
     * @param detail the client-facing explanation, used as the Problem Details {@code detail}
     */
    public InvalidRequestException(String detail) {
        super(detail);
    }
}
