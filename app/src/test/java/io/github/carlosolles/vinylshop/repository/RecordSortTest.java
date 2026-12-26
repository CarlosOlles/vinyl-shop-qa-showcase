package io.github.carlosolles.vinylshop.repository;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.RecordSort;
import io.github.carlosolles.vinylshop.service.CatalogueService;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import io.github.carlosolles.vinylshop.support.TestDataBuilders.RecordBuilder;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;

/**
 * The orders of the catalogue against PostgreSQL (issue #131): each one alone, records
 * that share the price and the year, and an order together with the search, the filters
 * and the pages.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}: JPA, Flyway and the
 * repositories only, no web layer), on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> an order by a field the query does not know, or by a price
 * compared as text (100.00 before 9.90); records with the same price or year that appear
 * twice or never while somebody walks the pages; an order that is lost, restarts on each
 * page or changes the totals when a search and a filter apply too; a filter that is
 * forgotten when an order is chosen.
 *
 * <p><b>Why this layer:</b> the database sorts, and each page is a query of its own.
 * {@code CatalogueServiceTest} proves which order the service asks for, not what
 * PostgreSQL does with it.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. {@link CatalogueService} is added to the
 * slice so that the orders are the ones of the shop, not a copy written here. The rows of
 * each test have a style or a title of their own and are rolled back with it.
 */
@DataJpaTest
// Keep the container's datasource: by default the slice would look for an
// embedded database instead, and there is none (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({PostgresTestcontainer.class, CatalogueService.class})
class RecordSortTest {

    /** Only the rows of a test: no seed record has this style. */
    private static final RecordFilter TEST_STYLE = new RecordFilter(null, null, null, null, "Test Style", null);

    @Autowired
    private CatalogueService catalogue;

    @Autowired
    private TestEntityManager entityManager;

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        // As text, 100.00 would go before 9.90.
        "PRICE_ASC, B C A",
        "PRICE_DESC, A C B",
        "YEAR_ASC, C A B",
        "YEAR_DESC, B A C",
        // The last one added is C, which has the earliest year.
        "NEWEST, C B A"
    })
    void eachOrderSortsTheRecords(RecordSort sort, String expected) {
        add("A", "100.00", 1980, "Test Style");
        add("B", "9.90", 2001, "Test Style");
        add("C", "10.00", 1969, "Test Style");

        assertThat(titles(catalogue.listRecords(TEST_STYLE, sort, 0, 20))).containsExactly(expected.split(" "));
    }

    @ParameterizedTest
    @EnumSource(value = RecordSort.class, mode = EnumSource.Mode.EXCLUDE, names = "NEWEST")
    void recordsWithTheSamePriceAndYearGoByTheOrderTheyWereAdded(RecordSort sort) {
        for (String title : List.of("A", "B", "C", "D", "E")) {
            add(title, "20.00", 1990, "Test Style");
        }
        // Edge case: PostgreSQL often returns new rows by id by chance, which would hide a
        // missing tie-breaker. An UPDATE writes the row again, so A and C move to the end.
        moveToTheEndOfTheTable("A");
        moveToTheEndOfTheTable("C");

        assertThat(titles(catalogue.listRecords(TEST_STYLE, sort, 0, 2))).containsExactly("A", "B");
        assertThat(titles(catalogue.listRecords(TEST_STYLE, sort, 1, 2))).containsExactly("C", "D");
        assertThat(titles(catalogue.listRecords(TEST_STYLE, sort, 2, 2))).containsExactly("E");
    }

    @Test
    void orderCombinesWithTheSearchAFilterAndThePages() {
        add("Sort test A", "30.00", 1990, "Jazz");
        add("Sort test B", "10.00", 1990, "Jazz");
        // The cheapest two do not match: one by its style, the other by its title.
        add("Sort test, other style", "1.00", 1990, "Rock");
        add("Other title", "2.00", 1990, "Jazz");
        add("Sort test C", "20.00", 1990, "Jazz");
        add("Sort test D", "10.00", 1990, "Jazz");
        add("Sort test E", "5.00", 1990, "Jazz");
        RecordFilter filter = new RecordFilter("sort test", null, null, null, "Jazz", null);

        List<Page<Record>> pages = List.of(
                catalogue.listRecords(filter, RecordSort.PRICE_ASC, 0, 2),
                catalogue.listRecords(filter, RecordSort.PRICE_ASC, 1, 2),
                catalogue.listRecords(filter, RecordSort.PRICE_ASC, 2, 2));

        assertThat(titles(pages.get(0))).containsExactly("Sort test E", "Sort test B");
        assertThat(titles(pages.get(1))).containsExactly("Sort test D", "Sort test C");
        assertThat(titles(pages.get(2))).containsExactly("Sort test A");
        // The totals are the ones of the same request without an order.
        assertThat(catalogue.listRecords(filter, null, 0, 2).getTotalElements()).isEqualTo(5);
        assertThat(pages).allSatisfy(page -> {
            assertThat(page.getTotalElements()).isEqualTo(5);
            assertThat(page.getTotalPages()).isEqualTo(3);
        });
    }

    @ParameterizedTest
    @EnumSource(RecordSort.class)
    void everyFilterStillAppliesInEveryOrder(RecordSort sort) {
        RecordFilter filter = new RecordFilter(null, 1970, 1979, "Test Label", "Test Style", Format.EP);
        entityManager.persist(matching("Match").build());
        // Each of these fails one filter only, so the title of an extra record says which
        // filter was forgotten.
        entityManager.persist(matching("Too early").withYear(1969).build());
        entityManager.persist(matching("Too late").withYear(1980).build());
        entityManager.persist(matching("Other label").withLabel("Other Label").build());
        entityManager.persist(matching("Other style").withStyle("Other Style").build());
        entityManager.persist(matching("Other format").withFormat(Format.LP).build());
        entityManager.flush();

        Page<Record> page = catalogue.listRecords(filter, sort, 0, 20);

        assertThat(titles(page)).containsExactly("Match");
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    /** A record that passes every filter of {@link #everyFilterStillAppliesInEveryOrder}. */
    private static RecordBuilder matching(String title) {
        return aRecord()
                .withTitle(title)
                .withYear(1975)
                .withLabel("Test Label")
                .withStyle("Test Style")
                .withFormat(Format.EP);
    }

    private void add(String title, String price, int year, String style) {
        entityManager.persistAndFlush(aRecord()
                .withTitle(title)
                .withPrice(new BigDecimal(price))
                .withYear(year)
                .withStyle(style)
                .build());
    }

    private void moveToTheEndOfTheTable(String title) {
        int updated = entityManager.getEntityManager()
                .createNativeQuery("update record set stock = stock where title = :title and style = 'Test Style'")
                .setParameter("title", title)
                .executeUpdate();
        assertThat(updated).isEqualTo(1);
    }

    private static List<String> titles(Page<Record> page) {
        return page.getContent().stream().map(Record::getTitle).toList();
    }
}
