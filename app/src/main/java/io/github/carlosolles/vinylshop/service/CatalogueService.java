package io.github.carlosolles.vinylshop.service;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the catalogue: a page at a time, or one record by its id.
 *
 * <p>The pagination rules are in {@code docs/api-conventions.md}, section 5: page
 * numbers are zero-based, the page size defaults to {@value #DEFAULT_PAGE_SIZE} and
 * is capped (not rejected) at {@value #MAX_PAGE_SIZE}, and a page past the last one
 * is an empty page with the totals of the whole catalogue. The lower bounds
 * ({@code page >= 0}, {@code size >= 1}) are checked by Bean Validation in the
 * controller before this class is called.
 */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    /** Records per page when the client does not ask for a size. */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** Largest page size served; a larger request gets this size (owner decision, issue #8). */
    public static final int MAX_PAGE_SIZE = 100;

    /**
     * The catalogue order: by id, which is the order records were added (the seed
     * rows in {@code V3__seed_catalogue.sql} order). The id is unique, so walking
     * every page returns every record exactly once. Ordering by artist or title
     * would depend on the database collation, which differs between the Alpine
     * image used locally and in CI and the hosted database, so the first page
     * could change between environments. Sorting is a v2 feature.
     */
    static final Sort CATALOGUE_ORDER = Sort.by(Sort.Direction.ASC, "id");

    private final RecordRepository records;

    public CatalogueService(RecordRepository records) {
        this.records = records;
    }

    /**
     * One page of the catalogue.
     *
     * @param page zero-based page number, at least 0
     * @param size requested page size, at least 1, or {@code null} for the default;
     *     sizes above {@link #MAX_PAGE_SIZE} are capped
     * @return the records of the page; {@link Page#getSize()} is the size actually
     *     used and the totals always describe the whole catalogue
     */
    public Page<Record> listRecords(int page, @Nullable Integer size) {
        Pageable pageable = PageRequest.of(page, effectiveSize(size), CATALOGUE_ORDER);
        // JPA takes the row offset as an int (Query#setFirstResult), and Spring Data
        // fails with an exception (a 500) when page * size does not fit. Such a page
        // is far past the last one anyway, so answer it like any other page past the
        // end: empty, with the real totals.
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            return new PageImpl<>(List.of(), pageable, records.count());
        }
        return records.findAll(pageable);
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

    /** Applies the default and the cap to a requested page size. */
    static int effectiveSize(@Nullable Integer requested) {
        if (requested == null) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, MAX_PAGE_SIZE);
    }
}
