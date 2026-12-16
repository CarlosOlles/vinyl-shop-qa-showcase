package io.github.carlosolles.vinylshop.domain;

/**
 * Physical format of a record. Stored by name in {@code record.format}; the
 * {@code record_format_known} check constraint in {@code V2__create_record.sql}
 * lists the same values, so adding a format means changing both.
 */
public enum Format {
    /** Long play, 12 inch. */
    LP,
    /** Extended play: a few tracks, 7 or 12 inch. */
    EP,
    /** One or two tracks, usually 7 inch. */
    SINGLE
}
