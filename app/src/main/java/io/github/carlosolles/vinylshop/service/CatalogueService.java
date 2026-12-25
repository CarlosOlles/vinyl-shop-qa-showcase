package io.github.carlosolles.vinylshop.service;

import io.github.carlosolles.vinylshop.api.error.InvalidRequestException;
import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.RecordSort;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.repository.YearRange;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the catalogue: a filtered page at a time, one record by its id, and the
 * filter values that exist (facets).
 *
 * <p>The pagination rules are in {@code docs/api-conventions.md}, section 5: page
 * numbers are zero-based, the page size defaults to {@value #DEFAULT_PAGE_SIZE} and
 * is capped (not rejected) at {@value #MAX_PAGE_SIZE}, and a page past the last one
 * is an empty page with the totals of the whole result. The orders are in section 10
 * (Task 81). The lower bounds
 * ({@code page >= 0}, {@code size >= 1}) and the conversion of the filter values
 * (a known format or order, integer years) are checked by Spring MVC in the controller
 * before this class is called; the rule between two values ({@code yearFrom} not
 * after {@code yearTo}) is checked here.
 */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    /** Records per page when the client does not ask for a size. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** Largest page size served; a larger request gets this size (owner decision, issue #8). */
    public static final int MAX_PAGE_SIZE = 100;

    /**
     * The default order, and the end of every other one but {@code NEWEST}
     * ({@link #orderOf}): by id, which is the order records were added (the seed rows
     * in {@code V3__seed_catalogue.sql} order). The id is unique, so walking every
     * page returns every record exactly once, filtered or not. Ordering by artist or
     * title would depend on the database collation, which can differ between
     * PostgreSQL servers (the Alpine image used here and a Debian-based one, for
     * example), so the first page could change with the image. Price, year and id are
     * numbers and do not have that problem.
     */
    static final Sort CATALOGUE_ORDER = Sort.by(Sort.Direction.ASC, "id");

    /**
     * The order of the label and style facets, decided here rather than with SQL
     * {@code ORDER BY} for the same reason as {@link #CATALOGUE_ORDER}: the same on
     * every database. Alphabetical for a person (the JDK's root-locale collator:
     * {@code Capitol} before {@code CBS}, an accented letter next to its plain
     * one), then plain {@code String} order as a tie-breaker, so two different
     * values never compare as equal and the order is total.
     */
    static final Comparator<String> FACET_ORDER =
            Comparator.comparing((String value) -> value, Collator.getInstance(Locale.ROOT))
                    .thenComparing(Comparator.naturalOrder());

    private final RecordRepository records;

    public CatalogueService(RecordRepository records) {
        this.records = records;
    }

    /**
     * One page of the records matching {@code filter}.
     *
     * @param filter the filters to apply; {@link RecordFilter#NONE} for the whole catalogue
     * @param sort the order, or {@code null} for the default one; it never changes which
     *     records match
     * @param page zero-based page number, at least 0
     * @param size requested page size, at least 1, or {@code null} for the default;
     *     sizes above {@link #MAX_PAGE_SIZE} are capped
     * @return the records of the page; {@link Page#getSize()} is the size actually
     *     used and the totals count every matching record
     * @throws InvalidRequestException when {@code yearFrom} is after {@code yearTo}
     */
    public Page<Record> listRecords(
            RecordFilter filter, @Nullable RecordSort sort, int page, @Nullable Integer size) {
        if (filter.hasYearsInWrongOrder()) {
            throw new InvalidRequestException("yearFrom (" + filter.yearFrom()
                    + ") must not be greater than yearTo (" + filter.yearTo() + ").");
        }
        Pageable pageable = PageRequest.of(page, effectiveSize(size), orderOf(sort));
        // JPA takes the row offset as an int (Query#setFirstResult), and Spring Data
        // fails with an exception (a 500) when page * size does not fit. Such a page
        // is far past the last one anyway, so answer it like any other page past the
        // end: empty, with the real totals of the filtered result.
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            return new PageImpl<>(List.of(), pageable, records.countMatching(filter));
        }
        return records.findMatching(filter, pageable);
    }

    /**
     * One record by its id.
     *
     * <p>Any {@code long} is a well-formed id, so an id no record has (including 0
     * and negative ids) is an unknown record, a 404, not a malformed one
     * (docs/api-conventions.md, section 3).
     *
     * @throws ResourceNotFoundException when no record has this id
     */
    public Record getRecord(long id) {
        return records.findById(id).orElseThrow(() -> new ResourceNotFoundException("Record", id));
    }

    /**
     * The filter values that exist in the whole catalogue, each list sorted and
     * without duplicates, and the year span. Not narrowed by any filter: the
     * frontend shows every option at all times.
     */
    public CatalogueFacets facets() {
        YearRange years = records.findYearRange();
        return new CatalogueFacets(
                records.findDistinctLabels().stream().sorted(FACET_ORDER).toList(),
                records.findDistinctStyles().stream().sorted(FACET_ORDER).toList(),
                records.findDistinctFormats().stream().sorted(Comparator.comparing(Format::name)).toList(),
                years.min(),
                years.max());
    }

    /**
     * What each order means for the query. Many records share a price or a year, and
     * PostgreSQL may give those back in another order for each page, so a record could
     * appear twice or never. The id, which is unique, ends every order for that reason,
     * and it is ascending also when the price or the year is not (section 10).
     * https://www.postgresql.org/docs/18/queries-limit.html
     */
    private static Sort orderOf(@Nullable RecordSort sort) {
        if (sort == null) {
            return CATALOGUE_ORDER;
        }
        return switch (sort) {
            case LOWEST_PRICE -> Sort.by(Sort.Direction.ASC, "price").and(CATALOGUE_ORDER);
            case PRICE_DESC -> Sort.by(Sort.Direction.DESC, "price").and(CATALOGUE_ORDER);
            case YEAR_ASC -> Sort.by(Sort.Direction.ASC, "year").and(CATALOGUE_ORDER);
            case YEAR_DESC -> Sort.by(Sort.Direction.DESC, "year").and(CATALOGUE_ORDER);
            case NEWEST -> Sort.by(Sort.Direction.DESC, "id");
        };
    }

    /** Applies the default and the cap to a requested page size. */
    static int effectiveSize(@Nullable Integer requested) {
        if (requested == null) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, MAX_PAGE_SIZE);
    }
}
