package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Turns a {@link RecordFilter} into a JPA Criteria query (Spring Data
 * {@link Specification}).
 *
 * <p>Each filter is its own specification and returns {@code null} when its value
 * is not set; Spring Data leaves a {@code null} predicate out of
 * {@link Specification#allOf}, so an unset filter adds no SQL at all and
 * {@link RecordFilter#NONE} reads the whole catalogue. The values are bound as
 * query parameters, never concatenated into SQL.
 *
 * <p>{@code RecordFilterTest} runs every filter and combination against PostgreSQL.
 */
public final class RecordSpecifications {

    private RecordSpecifications() {}

    /** Records matching every filter that is set (AND). */
    public static Specification<Record> matching(RecordFilter filter) {
        return Specification.allOf(
                yearFrom(filter.yearFrom()),
                yearTo(filter.yearTo()),
                label(filter.label()),
                style(filter.style()),
                format(filter.format()));
    }

    /** Released in {@code year} or later (inclusive bound). */
    static Specification<Record> yearFrom(@Nullable Integer year) {
        return (root, query, cb) -> year == null ? null : cb.greaterThanOrEqualTo(root.get("year"), year);
    }

    /** Released in {@code year} or earlier (inclusive bound). */
    static Specification<Record> yearTo(@Nullable Integer year) {
        return (root, query, cb) -> year == null ? null : cb.lessThanOrEqualTo(root.get("year"), year);
    }

    static Specification<Record> label(@Nullable String label) {
        return (root, query, cb) -> label == null ? null : cb.equal(root.get("label"), label);
    }

    static Specification<Record> style(@Nullable String style) {
        return (root, query, cb) -> style == null ? null : cb.equal(root.get("style"), style);
    }

    static Specification<Record> format(@Nullable Format format) {
        return (root, query, cb) -> format == null ? null : cb.equal(root.get("format"), format);
    }
}
