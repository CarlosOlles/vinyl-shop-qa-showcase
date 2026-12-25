package io.github.carlosolles.vinylshop.domain;

/**
 * A cart asked for more copies of a record than the shop has. The request is valid; the
 * state of the shop refuses it, so it is answered with 409 Problem Details (ADR 0011).
 *
 * <p>The message becomes the response's {@code detail}, which the page shows to the
 * shopper: it names the record by its title and says how many copies there are.
 */
public class NotEnoughStockException extends RuntimeException {

    public NotEnoughStockException(Record record) {
        super(message(record.getTitle(), record.getStock()));
    }

    private static String message(String title, int stock) {
        return switch (stock) {
            case 0 -> "\"" + title + "\" is sold out.";
            case 1 -> "Only 1 copy of \"" + title + "\" is in stock.";
            default -> "Only " + stock + " copies of \"" + title + "\" are in stock.";
        };
    }
}
