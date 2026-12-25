package io.github.carlosolles.vinylshop.api.error;

/**
 * A resource the client asked for by its identifier does not exist, for example
 * an unknown record or cart. Answered with 404 Problem Details.
 *
 * <p>The message becomes the response's {@code detail}, so it is written for the
 * API's client: it names the kind of resource and the identifier the client sent,
 * and nothing about how the lookup was done.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * @param resource the kind of resource, as a client calls it (e.g. "Record", "Cart")
     * @param id the identifier from the request
     */
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " " + id + " was not found.");
    }

    /**
     * For something that has no identifier of its own, such as the discount code of a cart.
     *
     * @param detail the whole sentence for the client
     */
    public ResourceNotFoundException(String detail) {
        super(detail);
    }
}
