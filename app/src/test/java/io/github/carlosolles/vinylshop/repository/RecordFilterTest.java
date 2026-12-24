package io.github.carlosolles.vinylshop.repository;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

/**
 * The catalogue filters and the facet queries of {@link RecordRepository} against
 * the seed catalogue (issue #10): each filter alone, both year bounds, combinations,
 * no match, pagination over a filtered result, and the distinct values and year
 * span the facets endpoint shows.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}: JPA, Flyway and the
 * repositories only, no web layer), on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> an off-by-one on a year bound ({@code >} instead of
 * {@code >=}), the two bounds swapped, a filter that is ignored or joined with OR,
 * an unset filter that still restricts the query, a label or style matched
 * loosely (case-insensitively or as a substring), a null character in a label or
 * style, which PostgreSQL refuses, ending as an error, a filtered page whose totals
 * count the whole catalogue, pages of a filtered result that overlap or skip a
 * record, and facets with duplicates, missing values or a wrong year span.
 *
 * <p><b>Why this layer:</b> the predicates are SQL that PostgreSQL executes; only
 * the real engine proves what they match (ADR 0001). {@code CatalogueServiceTest}
 * only proves which filter the service passes on.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The expected records are derived
 * from the whole catalogue with a plain Java predicate (an oracle independent of
 * the SQL), and the seed rows chosen for issue #10 (years 1969, 1970, 1975, 1980,
 * 1981; "Jazz" with more rows than one page) make the boundaries visible. Rows a
 * test adds are rolled back with the test (cleanup rule in {@code TestDataBuilders}).
 */
@DataJpaTest
// Keep the container's datasource: by default the slice would look for an
// embedded database instead, and there is none (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class RecordFilterTest {

    private static final Pageable ALL_BY_ID = PageRequest.of(0, 1000, Sort.by("id"));

    @Autowired
    private RecordRepository repository;

    private List<Record> catalogue;

    @BeforeEach
    void loadCatalogue() {
        catalogue = repository.findAll(Sort.by("id"));
    }

    @Test
    void yearRangeIncludesBothBounds() {
        // Issue #10, "Year range includes both bounds".
        List<Record> found = matching(new RecordFilter(null, 1970, 1980, null, null, null));

        assertThat(found).extracting(Record::getYear)
                .contains(1970, 1975, 1980)
                .doesNotContain(1969, 1981)
                .allSatisfy(year -> assertThat(year).isBetween(1970, 1980));
        assertThat(found).isEqualTo(expected(r -> r.getYear() >= 1970 && r.getYear() <= 1980));
    }

    @Test
    void onlyYearFromIsAnOpenRangeUpwards() {
        // Issue #10, "Only one year bound".
        List<Record> found = matching(new RecordFilter(null, 1980, null, null, null, null));

        assertThat(found).extracting(Record::getYear).contains(1980, 2018).doesNotContain(1979);
        assertThat(found).isEqualTo(expected(r -> r.getYear() >= 1980));
    }

    @Test
    void onlyYearToIsAnOpenRangeDownwards() {
        List<Record> found = matching(new RecordFilter(null, null, 1970, null, null, null));

        assertThat(found).extracting(Record::getYear).contains(1970, 1954).doesNotContain(1971);
        assertThat(found).isEqualTo(expected(r -> r.getYear() <= 1970));
    }

    @Test
    void sameYearOnBothBoundsIsThatYearOnly() {
        // Issue #10, "Same year on both bounds": the seed has two records from 1975.
        List<Record> found = matching(new RecordFilter(null, 1975, 1975, null, null, null));

        assertThat(found).hasSize(2).extracting(Record::getYear).containsOnly(1975);
    }

    static Stream<Arguments> singleFilters() {
        // Issue #10, "Single filter".
        return Stream.of(
                Arguments.of("label Blue Note", new RecordFilter(null, null, null, "Blue Note", null, null),
                        (Predicate<Record>) r -> r.getLabel().equals("Blue Note")),
                Arguments.of("style Jazz", new RecordFilter(null, null, null, null, "Jazz", null),
                        (Predicate<Record>) r -> r.getStyle().equals("Jazz")),
                Arguments.of("format LP", new RecordFilter(null, null, null, null, null, Format.LP),
                        (Predicate<Record>) r -> r.getFormat() == Format.LP),
                Arguments.of("format EP", new RecordFilter(null, null, null, null, null, Format.EP),
                        (Predicate<Record>) r -> r.getFormat() == Format.EP),
                Arguments.of("format SINGLE", new RecordFilter(null, null, null, null, null, Format.SINGLE),
                        (Predicate<Record>) r -> r.getFormat() == Format.SINGLE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("singleFilters")
    void singleFilterReturnsExactlyTheMatchingRecords(String name, RecordFilter filter, Predicate<Record> oracle) {
        List<Record> found = matching(filter);

        // Not empty, or the comparison below would prove nothing.
        assertThat(found).isNotEmpty();
        assertThat(found).isEqualTo(expected(oracle));
        assertThat(found).hasSizeLessThan(catalogue.size());
    }

    @Test
    void noFilterIsTheWholeCatalogue() {
        assertThat(matching(RecordFilter.NONE)).isEqualTo(catalogue);
    }

    @Test
    void filtersCombineWithAnd() {
        // Issue #10, "Filters are combined with AND". A row of the test's own that
        // matches every filter but the style must not come back (OR would return it).
        repository.saveAndFlush(aRecord().withLabel("Columbia").withStyle("Rock").withYear(1965).build());
        catalogue = repository.findAll(Sort.by("id"));

        List<Record> found = matching(new RecordFilter(null, 1959, 1970, "Columbia", "Jazz", Format.LP));

        // Take Five (Columbia, Jazz, 1959) is a SINGLE: excluded by the format alone.
        assertThat(found).extracting(Record::getTitle)
                .containsExactlyInAnyOrder("Kind of Blue", "Mingus Ah Um", "Time Out", "Bitches Brew");
        assertThat(found).isEqualTo(expected(r -> r.getYear() >= 1959
                && r.getYear() <= 1970
                && r.getLabel().equals("Columbia")
                && r.getStyle().equals("Jazz")
                && r.getFormat() == Format.LP));
    }

    @Test
    void labelAndStyleAreExactMatches() {
        // Edge cases: the values come from the facets, so a different case, a
        // fragment or a padded value matches nothing.
        assertThat(matching(new RecordFilter(null, null, null, "blue note", null, null))).isEmpty();
        assertThat(matching(new RecordFilter(null, null, null, "Blue", null, null))).isEmpty();
        assertThat(matching(new RecordFilter(null, null, null, "Blue Note ", null, null))).isEmpty();
        assertThat(matching(new RecordFilter(null, null, null, null, "JAZZ", null))).isEmpty();
    }

    static Stream<Arguments> filtersWithANullCharacter() {
        // Without the null character, "Blue Note" and "Jazz" would find records.
        return Stream.of(
                Arguments.of("label alone", new RecordFilter(null, null, null, "\0", null, null)),
                Arguments.of("label inside a value", new RecordFilter(null, null, null, "Blue\0 Note", null, null)),
                Arguments.of("style alone", new RecordFilter(null, null, null, null, "\0", null)),
                Arguments.of("style inside a value", new RecordFilter(null, null, null, null, "Ja\0zz", null)));
    }

    @ParameterizedTest(name = "null character in {0}")
    @MethodSource("filtersWithANullCharacter")
    void nullCharacterMatchesNothing(String where, RecordFilter filter) {
        // Edge case: PostgreSQL cannot store U+0000 and refuses it in a parameter, so
        // no record has such a label or style: an empty page, not an error.
        Page<Record> page = repository.findMatching(filter, PageRequest.of(0, 20, Sort.by("id")));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        // The query behind a page too far out for JPA (CatalogueService).
        assertThat(repository.countMatching(filter)).isZero();
    }

    @Test
    void combinationNothingMatchesIsAnEmptyPageWithZeroTotals() {
        // Issue #10, "Combined filters with no results": not an error.
        Page<Record> page = repository.findMatching(
                new RecordFilter(null, 1980, 1990, "Blue Note", "Jazz", Format.LP), PageRequest.of(0, 20, Sort.by("id")));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }

    @Test
    void walkingEveryPageOfAFilteredResultReturnsEachMatchExactlyOnce() {
        // Issue #10, "Filters work with pagination": Jazz has 23 seed rows, more than
        // a page of 20, and size 5 makes several pages and a partial last one.
        RecordFilter jazz = new RecordFilter(null, null, null, null, "Jazz", null);
        List<Record> matches = expected(r -> r.getStyle().equals("Jazz"));
        int size = 5;
        int pages = (matches.size() + size - 1) / size;
        List<Long> seen = new ArrayList<>();

        for (int number = 0; number < pages; number++) {
            Page<Record> page = repository.findMatching(jazz, PageRequest.of(number, size, Sort.by("id")));
            assertThat(page.getTotalElements()).isEqualTo(matches.size());
            assertThat(page.getTotalPages()).isEqualTo(pages);
            page.getContent().forEach(record -> seen.add(record.getId()));
        }

        assertThat(matches).hasSizeGreaterThan(20);
        assertThat(seen).doesNotHaveDuplicates()
                .isEqualTo(matches.stream().map(Record::getId).toList());
    }

    @Test
    void countMatchingCountsTheFilteredRecordsOnly() {
        RecordFilter filter = new RecordFilter(null, 1970, 1980, null, null, null);

        assertThat(repository.countMatching(filter))
                .isEqualTo(expected(r -> r.getYear() >= 1970 && r.getYear() <= 1980).size())
                .isLessThan(catalogue.size());
        assertThat(repository.countMatching(RecordFilter.NONE)).isEqualTo(catalogue.size());
    }

    @Test
    void facetsAreTheDistinctValuesOfTheCatalogue() {
        // Issue #10, "Filter options come from the catalogue": every value once,
        // nothing that no record has. Sorting is the service's job (unordered here).
        assertThat(repository.findDistinctLabels())
                .doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(distinct(Record::getLabel))
                .contains("Blue Note", "El Europeo Música");
        assertThat(repository.findDistinctStyles())
                .doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(distinct(Record::getStyle))
                .contains("Hip Hop");
        assertThat(repository.findDistinctFormats())
                .containsExactlyInAnyOrder(Format.LP, Format.EP, Format.SINGLE);
    }

    @Test
    void yearRangeSpansTheCatalogue() {
        // The seed spans 1954 to 2018 (V3 header).
        assertThat(repository.findYearRange()).isEqualTo(new YearRange(1954, 2018));
    }

    @Test
    void facetsFollowTheData() {
        // A row of the test's own widens the span and adds its label and style, so
        // the facets are computed, not constants that happen to match the seed.
        repository.saveAndFlush(aRecord().withYear(1900).withLabel("Test Label").withStyle("Test Style").build());

        assertThat(repository.findYearRange()).isEqualTo(new YearRange(1900, 2018));
        assertThat(repository.findDistinctLabels()).contains("Test Label");
        assertThat(repository.findDistinctStyles()).contains("Test Style");
    }

    private List<Record> matching(RecordFilter filter) {
        return repository.findMatching(filter, ALL_BY_ID).getContent();
    }

    private List<Record> expected(Predicate<Record> oracle) {
        return catalogue.stream().filter(oracle).toList();
    }

    private List<String> distinct(Function<Record, String> field) {
        return catalogue.stream().map(field).distinct().toList();
    }
}
