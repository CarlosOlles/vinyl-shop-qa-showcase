package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.SearchTermNormaliser;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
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
 * <p>{@code RecordFilterTest} runs every filter and combination against PostgreSQL;
 * {@code RecordSearchTest} does the same for the search.
 */
public final class RecordSpecifications {

    private RecordSpecifications() {}

    /** Records matching the search term and every filter that is set (AND). */
    public static Specification<Record> matching(RecordFilter filter) {
        return Specification.allOf(
                search(filter.searchTerm()),
                yearFrom(filter.yearFrom()),
                yearTo(filter.yearTo()),
                label(filter.label()),
                style(filter.style()),
                format(filter.format()));
    }

    /**
     * Artist or title contains {@code term}, ignoring case and accents:
     * {@code lower(unaccent(column)) LIKE lower(unaccent(pattern)) ESCAPE '\'} on
     * both columns, joined with OR.
     *
     * <p>Both sides go through the same PostgreSQL functions, so {@code camaron},
     * {@code CAMARÓN} and {@code Camarón} all match {@code Camarón}; folding only
     * the column (or only the term) would break one of them (plan, section 6, bug
     * v2). {@code unaccent} is the extension enabled in {@code V1__baseline.sql};
     * it is not in Hibernate's function registry, so it is called by name.
     *
     * <p>The pattern, whose wildcards are escaped by
     * {@link SearchTermNormaliser#containsPattern(String)}, is a bound JDBC
     * parameter. JPA's {@code cb.literal(...)} would be inlined into the SQL text
     * (escaped by Hibernate, but still the user's text inside the statement), and
     * standard JPA has no other way to pass a plain value to a function, hence
     * Hibernate's {@link HibernateCriteriaBuilder#value(Object)}. Hibernate is the
     * JPA provider of this app, so the builder Spring Data passes in is always one.
     *
     * @param term a normalised term, or {@code null} for no search
     */
    static Specification<Record> search(@Nullable String term) {
        return (root, query, cb) -> {
            if (term == null) {
                return null;
            }
            String like = SearchTermNormaliser.containsPattern(term);
            Expression<String> pattern = folded(cb, ((HibernateCriteriaBuilder) cb).value(like));
            return cb.or(
                    cb.like(folded(cb, root.get("artist")), pattern, SearchTermNormaliser.LIKE_ESCAPE),
                    cb.like(folded(cb, root.get("title")), pattern, SearchTermNormaliser.LIKE_ESCAPE));
        };
    }

    /** {@code lower(unaccent(value))}: the case- and accent-insensitive form compared by the search. */
    private static Expression<String> folded(CriteriaBuilder cb, Expression<String> value) {
        return cb.lower(cb.function("unaccent", String.class, value));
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
