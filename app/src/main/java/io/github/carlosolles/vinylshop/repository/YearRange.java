package io.github.carlosolles.vinylshop.repository;

import org.jspecify.annotations.Nullable;

/**
 * The earliest and latest release year in the catalogue, read by
 * {@link RecordRepository#findYearRange()}. Both are {@code null} when the catalogue
 * is empty (SQL {@code min} and {@code max} over no rows).
 */
public record YearRange(@Nullable Integer min, @Nullable Integer max) {}
