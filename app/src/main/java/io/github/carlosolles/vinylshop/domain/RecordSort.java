package io.github.carlosolles.vinylshop.domain;

/**
 * An order a client can ask for in {@code GET /api/records?sort=} (issue #131). The
 * names are the values of the API (docs/api-conventions.md, section 10; ADR 0011),
 * so renaming one breaks clients.
 *
 * <p>The default order has no value here: it is the absence of one ({@code null}).
 * {@code CatalogueService} says what each value means for the query, and ends every
 * order with the record id.
 */
public enum RecordSort {
    /** From the cheapest to the most expensive. */
    LOWEST_PRICE,
    /** From the most expensive to the cheapest. */
    PRICE_DESC,
    /** From the earliest release year to the last. */
    YEAR_ASC,
    /** From the last release year to the earliest. */
    YEAR_DESC,
    /** The last one added to the shop first. Not the release year. */
    NEWEST
}
