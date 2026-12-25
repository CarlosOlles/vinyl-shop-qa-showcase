package io.github.carlosolles.vinylshop.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Paging through the real catalogue: every page against PostgreSQL, and one request
 * through the whole stack; the record detail of a seed row and of an unknown id;
 * one filtered request, the wrong year order and the facets through the whole
 * stack (Task 19).
 *
 * <p><b>Layer:</b> integration (full Spring context, real PostgreSQL in
 * Testcontainers with the Flyway seed catalogue, MockMvc instead of a real port).
 *
 * <p><b>Risk covered:</b> pages that overlap or skip records (an order that is not
 * total, an off-by-one in the offset), totals that do not describe the whole
 * catalogue, a page past the last one that fails or loses its totals (issue #8),
 * a huge page number that the JPA offset cannot hold, and a price that loses its
 * two decimals on the way from {@code numeric(10,2)} to JSON; a record detail that
 * loses a column on the way from the table to JSON, or an unknown id that the
 * repository lookup turns into something other than a 404; filter parameters that
 * are bound but never reach the query, a year-order rule that ends as a 500 or an
 * empty page, and facets whose wiring from PostgreSQL to sorted JSON breaks.
 *
 * <p><b>Why this layer:</b> the order, the offset and the count are executed by
 * PostgreSQL and Hibernate; {@code CatalogueServiceTest} only proves which
 * {@code Pageable} the service asks for, not what the database returns for it.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The expectations are derived from
 * {@link RecordRepository#count()} rather than the seed's 66 rows, so the test
 * holds if a test elsewhere briefly adds rows (TestDataBuilders cleanup rule).
 * Same configuration as {@code ApplicationIntegrationTest}, so both share one
 * cached context and one container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CatalogueServiceIntegrationTest {

    @Autowired
    private CatalogueService catalogue;

    @Autowired
    private RecordRepository records;

    @Autowired
    private MockMvcTester mvc;

    private long total;

    @BeforeEach
    void countCatalogue() {
        total = records.count();
        // The seed alone has 66 rows; at least a few pages are needed for the walk
        // below to prove anything.
        assertThat(total).isGreaterThanOrEqualTo(66);
    }

    @Test
    void walkingEveryPageReturnsEveryRecordExactlyOnce() {
        // Issue #8, "Pages cover the whole catalogue without overlap", with size 5.
        int size = 5;
        List<Long> seen = new ArrayList<>();
        Page<Record> page = catalogue.listRecords(RecordFilter.NONE, null, 0, size);
        int expectedPages = (int) ((total + size - 1) / size);
        assertThat(page.getTotalPages()).isEqualTo(expectedPages);

        for (int number = 0; number < expectedPages; number++) {
            page = catalogue.listRecords(RecordFilter.NONE, null, number, size);
            assertThat(page.getNumber()).isEqualTo(number);
            assertThat(page.getTotalElements()).isEqualTo(total);
            // Every page is full except possibly the last.
            if (number < expectedPages - 1) {
                assertThat(page.getContent()).hasSize(size);
            } else {
                assertThat(page.getContent()).isNotEmpty().hasSizeLessThanOrEqualTo(size);
            }
            page.getContent().forEach(record -> seen.add(record.getId()));
        }

        assertThat(seen).doesNotHaveDuplicates().hasSize((int) total);
        assertThat(seen).containsExactlyInAnyOrderElementsOf(
                records.findAll().stream().map(Record::getId).toList());
        // The documented catalogue order: ascending id.
        assertThat(seen).isSorted();
    }

    @Test
    void firstPageUsesTheDefaultSize() {
        Page<Record> page = catalogue.listRecords(RecordFilter.NONE, null, 0, null);

        assertThat(page.getSize()).isEqualTo(20);
        assertThat(page.getContent()).hasSize(20);
        assertThat(page.getTotalElements()).isEqualTo(total);
        assertThat(page.getTotalPages()).isEqualTo((int) ((total + 19) / 20));
    }

    @Test
    void sizeAboveTheMaximumIsCappedTo100() {
        Page<Record> page = catalogue.listRecords(RecordFilter.NONE, null, 0, 1000);

        assertThat(page.getSize()).isEqualTo(100);
        assertThat(page.getContent()).hasSize((int) Math.min(total, 100));
    }

    @Test
    void pagePastTheLastOneIsEmptyWithTheTotals() {
        // Issue #8, "Page past the last one". Spring Data runs the count query only
        // in some cases; here the content is empty, so the totals must still come
        // from a real count, not from the (empty) content.
        int pastTheEnd = (int) ((total + 19) / 20);

        Page<Record> page = catalogue.listRecords(RecordFilter.NONE, null, pastTheEnd, 20);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getNumber()).isEqualTo(pastTheEnd);
        assertThat(page.getTotalElements()).isEqualTo(total);
        assertThat(page.getTotalPages()).isEqualTo(pastTheEnd);
    }

    @Test
    void hugePageNumbersAreEmptyPagesNotErrors() {
        // Edge cases on both sides of the int offset JPA accepts: offset 2^31-1
        // runs the query, a larger offset is answered without one.
        Page<Record> largestQueried = catalogue.listRecords(RecordFilter.NONE, null, Integer.MAX_VALUE, 1);
        Page<Record> beyondInt = catalogue.listRecords(RecordFilter.NONE, null, Integer.MAX_VALUE, 100);

        assertThat(largestQueried.getContent()).isEmpty();
        assertThat(largestQueried.getTotalElements()).isEqualTo(total);
        assertThat(beyondInt.getContent()).isEmpty();
        assertThat(beyondInt.getTotalElements()).isEqualTo(total);
    }

    @Test
    void endpointServesTheSeedCatalogueWithTwoDecimalPrices() {
        // Through the whole stack: database numeric(10,2) -> entity -> DTO -> JSON.
        // Seed record 1 is the first in catalogue order; every price has two decimals.
        assertThat(mvc.get().uri("/api/records?page=0&size=5"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.content.length()").isEqualTo(5);
                    json.assertThat().extractingPath("$.content[0].id").isEqualTo(1);
                    json.assertThat().extractingPath("$.size").isEqualTo(5);
                    json.assertThat().extractingPath("$.totalElements").isEqualTo((int) total);
                    json.assertThat().extractingPath("$.content[*].price")
                            .asInstanceOf(InstanceOfAssertFactories.list(String.class))
                            .allSatisfy(price -> assertThat(price).matches("^\\d+\\.\\d{2}$"));
                });
    }

    @Test
    void recordDetailServesASeedRecordWithEveryField() {
        // Issue #9, "Detail of an existing record", through the whole stack. Seed
        // row 1 is fixed (V3__seed_catalogue.sql is never modified); 24.90 has a
        // trailing zero that a serialiser dropping it would lose.
        assertThat(mvc.get().uri("/api/records/1"))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        {
                          "id": 1, "artist": "Miles Davis", "title": "Kind of Blue", "year": 1959,
                          "label": "Columbia", "style": "Jazz", "format": "LP", "price": "24.90", "stock": 12
                        }
                        """);
    }

    @Test
    void unknownRecordIdIsA404FromTheDatabaseLookup() {
        // Issue #9, "Missing record": an id the database has never assigned.
        assertThat(mvc.get().uri("/api/records/{id}", Long.MAX_VALUE))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.detail")
                .isEqualTo("Record " + Long.MAX_VALUE + " was not found.");
    }

    @Test
    void filteredRequestThroughTheWholeStack() {
        // Issue #10 through HTTP binding, the service and PostgreSQL: Rock from 1970
        // to 1980, both bounds inclusive. The expected count comes from the same
        // rule applied in Java to the whole catalogue.
        long expected = records.findAll().stream()
                .filter(r -> r.getStyle().equals("Rock") && r.getYear() >= 1970 && r.getYear() <= 1980)
                .count();

        assertThat(mvc.get().uri("/api/records?style=Rock&yearFrom=1970&yearTo=1980&size=100"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.totalElements").isEqualTo((int) expected);
                    json.assertThat().extractingPath("$.content[*].style")
                            .asInstanceOf(InstanceOfAssertFactories.list(String.class))
                            .hasSize((int) expected)
                            .containsOnly("Rock");
                    json.assertThat().extractingPath("$.content[*].year")
                            .asInstanceOf(InstanceOfAssertFactories.list(Integer.class))
                            .contains(1970, 1980)
                            .allSatisfy(year -> assertThat(year).isBetween(1970, 1980));
                });
    }

    @Test
    void yearsInTheWrongOrderAreA400ThroughTheWholeStack() {
        // Issue #10, "Year range in the wrong order": the service's rule reaches the
        // client as Problem Details.
        assertThat(mvc.get().uri("/api/records?yearFrom=1990&yearTo=1980"))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.detail")
                .isEqualTo("yearFrom (1990) must not be greater than yearTo (1980).");
    }

    @Test
    void facetsOfTheSeedCatalogueAreSortedAndSpanItsYears() {
        // Issue #10, "Filter options come from the catalogue", end to end: the
        // distinct values from PostgreSQL, sorted by the service, as JSON.
        assertThat(mvc.get().uri("/api/records/facets"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    json.assertThat().extractingPath("$.formats").asArray().containsExactly("EP", "LP", "SINGLE");
                    json.assertThat().extractingPath("$.styles").asArray().containsExactly(
                            "Electronic", "Flamenco", "Hip Hop", "Jazz", "Pop", "Rock", "Soul");
                    json.assertThat().extractingPath("$.labels").asArray()
                            .contains("Albert Productions", "Blue Note", "Virgin")
                            .startsWith("Albert Productions", "Apple", "Ariola", "Atlantic", "Blue Note", "Capitol")
                            .endsWith("Vertigo", "Virgin")
                            .doesNotHaveDuplicates();
                    json.assertThat().extractingPath("$.minYear").isEqualTo(1954);
                    json.assertThat().extractingPath("$.maxYear").isEqualTo(2018);
                });
    }
}
