package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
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
     * The conditions for a page in an order the client chose. The database has to find
     * all the matches before it can sort them, so the plain column comparisons are
     * written first and the search, which calls two functions per column, last.
     */
    static Specification<Record> matchingInOrder(RecordFilter filter) {
        return Specification.allOf(
                style(filter.style()),
                label(filter.label()),
                yearFrom(filter.yearFrom()),
                yearTo(filter.yearTo()),
                search(filter.searchTerm()));
    }

    /**
     * Artist or title contains {@code term}, ignoring case and accents:
     * {@code position(lower(unaccent(term)) in lower(unaccent(column))) > 0} on
     * both columns, joined with OR.
     *
     * <p>A substring search and not {@code LIKE}, so that no character is a wildcard.
     * Escaping the term for {@code LIKE} in Java is not enough: {@code unaccent} runs
     * later, in the query, and turns the full-width {@code \uFF05} and {@code \uFF3F}
     * into a plain {@code %} and {@code _} that nobody escaped (Task 67).
     *
     * <p>Both sides go through the same PostgreSQL functions, so {@code camaron},
     * {@code CAMARÓN} and {@code Camarón} all match {@code Camarón}; folding only
     * the column (or only the term) would break one of them (plan, section 6, bug
     * v2). {@code unaccent} is the extension enabled in {@code V1__baseline.sql};
     * it is not in Hibernate's function registry, so it is called by name.
     *
     * <p>The term is a bound JDBC parameter. JPA's {@code cb.literal(...)} would be
     * inlined into the SQL text (escaped by Hibernate, but still the user's text
     * inside the statement), and standard JPA has no other way to pass a plain value
     * to a function, hence Hibernate's {@link HibernateCriteriaBuilder#value(Object)}.
     * Hibernate is the JPA provider of this app, so the builder Spring Data passes in
     * is always one.
     *
     * @param term a normalised term, or {@code null} for no search
     */
    static Specification<Record> search(@Nullable String term) {
        return (root, query, cb) -> {
            if (term == null) {
                return null;
            }
            if (hasNullCharacter(term)) {
                return cb.disjunction();
            }
            Expression<String> value = ((HibernateCriteriaBuilder) cb).value(term);
            return cb.or(contains(cb, root.get("artist"), value), contains(cb, root.get("title"), value));
        };
    }

    /** Whether {@code column} contains {@code term}, both {@link #folded}. */
    private static Predicate contains(CriteriaBuilder cb, Expression<String> column, Expression<String> term) {
        // locate is 1-based; 0 means "not found".
        return cb.greaterThan(cb.locate(folded(cb, column), folded(cb, term)), 0);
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
        return equalTo("label", label);
    }

    static Specification<Record> style(@Nullable String style) {
        return equalTo("style", style);
    }

    static Specification<Record> format(@Nullable Format format) {
        return (root, query, cb) -> format == null ? null : cb.equal(root.get("format"), format);
    }

    /** The text column {@code attribute} is exactly {@code value}. */
    private static Specification<Record> equalTo(String attribute, @Nullable String value) {
        return (root, query, cb) -> {
            if (value == null) {
                return null;
            }
            return hasNullCharacter(value) ? cb.disjunction() : cb.equal(root.get(attribute), value);
        };
    }

    /**
     * Whether {@code value} contains U+0000. PostgreSQL cannot store that character
     * and fails the whole query when a parameter has it, a 500 for the client. No
     * record can contain it, so such a value matches nothing
     * ({@code cb.disjunction()}, an always-false predicate) and is never sent.
     */
    private static boolean hasNullCharacter(String value) {
        return value.indexOf('\0') >= 0;
    }
}
