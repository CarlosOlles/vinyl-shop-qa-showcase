package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Catalogue persistence: paging from {@link JpaRepository}, the search (Task 20)
 * and the catalogue filters (Task 19) through {@link RecordSpecifications}, and
 * the facet queries that tell the frontend which filter values exist.
 *
 * <p>The facet queries return the distinct values unsorted: the service sorts them
 * in Java, so the order does not depend on the database collation (see
 * {@code CatalogueService#FACET_ORDER}).
 */
public interface RecordRepository extends JpaRepository<Record, Long>, JpaSpecificationExecutor<Record> {

    /**
     * One page of the records matching {@code filter}; the page's totals count the
     * matching records only.
     */
    default Page<Record> findMatching(RecordFilter filter, Pageable pageable) {
        boolean ordered = !pageable.getSort().equals(Sort.by("id"));
        Specification<Record> matching =
                ordered ? RecordSpecifications.matchingInOrder(filter) : RecordSpecifications.matching(filter);
        return findAll(matching, pageable);
    }

    /** Number of records matching {@code filter}. */
    default long countMatching(RecordFilter filter) {
        return count(RecordSpecifications.matching(filter));
    }

    @Query("select distinct r.label from Record r")
    List<String> findDistinctLabels();

    @Query("select distinct r.style from Record r")
    List<String> findDistinctStyles();

    @Query("select distinct r.format from Record r")
    List<Format> findDistinctFormats();

    @Query("select new io.github.carlosolles.vinylshop.repository.YearRange(min(r.year), max(r.year)) from Record r")
    YearRange findYearRange();
}
