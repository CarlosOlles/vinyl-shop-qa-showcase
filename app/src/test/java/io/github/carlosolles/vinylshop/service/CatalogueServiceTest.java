package io.github.carlosolles.vinylshop.service;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.InvalidRequestException;
import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.RecordSort;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.repository.YearRange;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * The catalogue's pagination rules: default page size, the cap, the catalogue
 * order and the page too far out for JPA; the filters (Task 19): what reaches the
 * repository and the year range in the wrong order; the facets and their order;
 * and the lookup of one record by id; and what each order a client can choose means
 * (Task 81).
 *
 * <p><b>Layer:</b> unit (plain JUnit + Mockito, no Spring context, no database).
 *
 * <p><b>Risk covered:</b> a wrong default or cap (issue #8: default 20, maximum
 * 100, larger sizes capped rather than rejected), an order without a unique
 * tie-breaker (pages would overlap or skip records), and a huge page number that
 * crashes with a 500 instead of answering an empty page or counts the whole
 * catalogue instead of the filtered result; a filter dropped or changed on the way
 * to the repository, {@code yearFrom > yearTo} that runs a query instead of a 400
 * naming both values, equal bounds or a single bound wrongly rejected (issue #10);
 * facets in an order that depends on the input (the database's) order or on case,
 * or a year span lost; an unknown record id that does not end as the 404
 * exception, or whose message does not name the id; an order by the wrong field or in
 * the wrong direction, or without the id, ascending, to end it (issue #131).
 *
 * <p><b>Why this layer:</b> these are decisions made in the service before any
 * query runs, so the repository call it builds is the thing to check. PIT mutates
 * {@code service} with unit tests only (Task 33), so each rule needs a test here;
 * {@code CatalogueServiceIntegrationTest} proves the same paging against PostgreSQL
 * and {@code RecordFilterTest} what each filter matches there.
 *
 * <p><b>Real vs mocked:</b> the service is real; {@link RecordRepository} is a
 * Mockito mock that records the {@link RecordFilter} and {@link Pageable} it
 * receives and returns the facet values each test gives it.
 */
@ExtendWith(MockitoExtension.class)
class CatalogueServiceTest {

    @Mock
    private RecordRepository repository;

    private CatalogueService service;

    @BeforeEach
    void setUp() {
        service = new CatalogueService(repository);
    }

    @Test
    void missingSizeUsesTheDefaultOf20() {
        Pageable pageable = requestedPageable(0, null);

        assertThat(pageable.getPageSize()).isEqualTo(20).isEqualTo(CatalogueService.DEFAULT_PAGE_SIZE);
    }

    @ParameterizedTest(name = "size {0} -> {1}")
    @CsvSource({
        // Smallest valid size and an ordinary one pass through unchanged.
        "1, 1",
        "5, 5",
        // The boundary itself is allowed; one above it is capped.
        "100, 100",
        "101, 100",
        // The "size 1000" scenario of issue #8.
        "1000, 100",
        "2147483647, 100"
    })
    void sizeIsCappedAt100(int requested, int used) {
        assertThat(requestedPageable(0, requested).getPageSize()).isEqualTo(used);
    }

    @Test
    void requestedPageNumberIsPassedThrough() {
        Pageable pageable = requestedPageable(3, 5);

        assertThat(pageable.getPageNumber()).isEqualTo(3);
        assertThat(pageable.getOffset()).isEqualTo(15);
    }

    @Test
    void catalogueIsOrderedByIdAscending() {
        // The id is unique, so the order is total and pages can neither overlap nor
        // skip a record; it is also independent of the database collation.
        Pageable pageable = requestedPageable(0, null);

        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Order.asc("id")));
    }

    static Stream<Arguments> orders() {
        // Issue #131, "Choose an order" and "Records with the same price or year": the
        // id that ends the order is ascending also when the price or the year is not.
        return Stream.of(
                Arguments.of(RecordSort.LOWEST_PRICE, Sort.by(Sort.Order.asc("price"), Sort.Order.asc("id"))),
                Arguments.of(RecordSort.PRICE_DESC, Sort.by(Sort.Order.desc("price"), Sort.Order.asc("id"))),
                Arguments.of(RecordSort.YEAR_ASC, Sort.by(Sort.Order.asc("year"), Sort.Order.asc("id"))),
                Arguments.of(RecordSort.YEAR_DESC, Sort.by(Sort.Order.desc("year"), Sort.Order.asc("id"))),
                // The last one added, not the last release year.
                Arguments.of(RecordSort.NEWEST, Sort.by(Sort.Order.desc("id"))));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("orders")
    void chosenOrderReachesTheRepositoryWithTheFilterAndThePage(RecordSort sort, Sort expected) {
        RecordFilter filter = new RecordFilter("miles", null, null, null, "Jazz", null);
        when(repository.findMatching(eq(filter), any(Pageable.class))).thenReturn(Page.empty());

        service.listRecords(filter, sort, 2, 5);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findMatching(eq(filter), captor.capture());
        assertThat(captor.getValue().getSort()).isEqualTo(expected);
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void returnsThePageTheRepositoryFound() {
        Record record = aRecord().build();
        Page<Record> found = new PageImpl<>(List.of(record));
        when(repository.findMatching(any(RecordFilter.class), any(Pageable.class))).thenReturn(found);

        assertThat(service.listRecords(RecordFilter.NONE, null, 0, 5)).isSameAs(found);
    }

    @Test
    void pageWhoseOffsetDoesNotFitAnIntIsEmptyWithTheRealTotals() {
        // Edge case: JPA's setFirstResult takes an int, and Spring Data throws when
        // page * size is larger, which would surface as a 500. Such a page is past
        // the last one, so it must answer like one: empty, with the totals.
        when(repository.countMatching(any(RecordFilter.class))).thenReturn(66L);

        Page<Record> page = service.listRecords(RecordFilter.NONE, null, Integer.MAX_VALUE, 100);

        verify(repository, never()).findMatching(any(RecordFilter.class), any(Pageable.class));
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getNumber()).isEqualTo(Integer.MAX_VALUE);
        assertThat(page.getSize()).isEqualTo(100);
        assertThat(page.getTotalElements()).isEqualTo(66);
        assertThat(page.getTotalPages()).isEqualTo(1);
    }

    @Test
    void offsetOfExactlyIntMaxStillQueriesTheRepository() {
        // Boundary of the case above: page 2^31-1 with size 1 has the largest
        // offset JPA accepts, so the normal query runs.
        when(repository.findMatching(any(RecordFilter.class), any(Pageable.class))).thenReturn(Page.empty());

        service.listRecords(RecordFilter.NONE, null, Integer.MAX_VALUE, 1);

        verify(repository, never()).countMatching(any(RecordFilter.class));
        verify(repository).findMatching(any(RecordFilter.class), any(Pageable.class));
    }

    @Test
    void offsetJustAboveIntMaxSkipsTheQuery() {
        // Smallest offset past the int range: (2^31-1) * 2.
        when(repository.countMatching(any(RecordFilter.class))).thenReturn(0L);

        Page<Record> page = service.listRecords(RecordFilter.NONE, null, Integer.MAX_VALUE, 2);

        verify(repository, never()).findMatching(any(RecordFilter.class), any(Pageable.class));
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }

    @Test
    void getRecordReturnsTheRecordTheRepositoryFound() {
        Record record = aRecord().build();
        when(repository.findById(42L)).thenReturn(Optional.of(record));

        assertThat(service.getRecord(42)).isSameAs(record);
    }

    @Test
    void unknownRecordIsAResourceNotFoundNamingTheId() {
        // The message becomes the 404's detail, so it names the resource and the id.
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getRecord(42))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Record 42 was not found.");
    }

    @Test
    void filterReachesTheRepositoryUnchanged() {
        RecordFilter filter = new RecordFilter(null, 1970, 1980, "Blue Note", "Jazz", Format.LP);
        Page<Record> found = new PageImpl<>(List.of(aRecord().build()));
        when(repository.findMatching(eq(filter), any(Pageable.class))).thenReturn(found);

        assertThat(service.listRecords(filter, null, 0, 5)).isSameAs(found);
    }

    @Test
    void filteredPageKeepsTheCatalogueOrderAndTheSize() {
        // Filtering must not lose the id tie-breaker: issue #10, "Filters work with
        // pagination" (every matching record exactly once).
        RecordFilter filter = new RecordFilter(null, null, null, null, "Jazz", null);
        when(repository.findMatching(eq(filter), any(Pageable.class))).thenReturn(Page.empty());

        service.listRecords(filter, null, 1, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findMatching(eq(filter), captor.capture());
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by(Sort.Order.asc("id")));
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(10);
    }

    @Test
    void yearsInTheWrongOrderAreRejectedBeforeAnyQuery() {
        // Issue #10, "Year range in the wrong order". The message becomes the 400's
        // detail, so it names both parameters and the values sent.
        RecordFilter filter = new RecordFilter(null, 1990, 1980, null, null, null);

        assertThatThrownBy(() -> service.listRecords(filter, null, 0, null))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("yearFrom (1990) must not be greater than yearTo (1980).");
        verifyNoInteractions(repository);
    }

    @Test
    void yearsOneApartInTheWrongOrderAreRejected() {
        // Boundary just past equal bounds.
        RecordFilter filter = new RecordFilter(null, 1976, 1975, null, null, null);

        assertThatThrownBy(() -> service.listRecords(filter, null, 0, null)).isInstanceOf(InvalidRequestException.class);
    }

    @ParameterizedTest(name = "yearFrom={0}, yearTo={1} is a valid range")
    @CsvSource({
        // Issue #10, "Same year on both bounds": the boundary of the wrong-order rule.
        "1975, 1975",
        "1970, 1980",
        // "Only one year bound": the other one is open.
        "1980, ",
        ", 1970"
    })
    void validYearRangesAreQueried(Integer yearFrom, Integer yearTo) {
        RecordFilter filter = new RecordFilter(null, yearFrom, yearTo, null, null, null);
        when(repository.findMatching(eq(filter), any(Pageable.class))).thenReturn(Page.empty());

        service.listRecords(filter, null, 0, null);

        verify(repository).findMatching(eq(filter), any(Pageable.class));
    }

    @Test
    void pageTooFarOutCountsTheFilteredRecordsOnly() {
        // Edge case: the empty page answered without a query must carry the totals of
        // the filtered result, not of the whole catalogue.
        RecordFilter filter = new RecordFilter(null, null, null, "Blue Note", null, null);
        when(repository.countMatching(filter)).thenReturn(8L);

        Page<Record> page = service.listRecords(filter, null, Integer.MAX_VALUE, 100);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(8);
        verify(repository, never()).count();
    }

    @Test
    void wrongYearOrderIsRejectedEvenForAPageTooFarOut() {
        // The rule is checked first, whatever the page: a 400, not an empty 200.
        RecordFilter filter = new RecordFilter(null, 1990, 1980, null, null, null);

        assertThatThrownBy(() -> service.listRecords(filter, null, Integer.MAX_VALUE, 100))
                .isInstanceOf(InvalidRequestException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void facetsAreSortedAlphabeticallyForAPerson() {
        // Edge cases: plain String order would put "CBS" before "Capitol" (upper case
        // first) and "Émile" after "Fania" (accented letters after z).
        when(repository.findDistinctLabels()).thenReturn(List.of("Fania", "Columbia", "Émile", "CBS", "Capitol"));
        when(repository.findDistinctStyles()).thenReturn(List.of("Rock", "jazz fusion", "Hip Hop", "Jazz"));
        when(repository.findDistinctFormats()).thenReturn(List.of(Format.SINGLE, Format.LP, Format.EP));
        when(repository.findYearRange()).thenReturn(new YearRange(1954, 2018));

        CatalogueFacets facets = service.facets();

        assertThat(facets.labels()).containsExactly("Capitol", "CBS", "Columbia", "Émile", "Fania");
        assertThat(facets.styles()).containsExactly("Hip Hop", "Jazz", "jazz fusion", "Rock");
        // Formats by name, not by the enum's declaration order (LP, EP, SINGLE).
        assertThat(facets.formats()).containsExactly(Format.EP, Format.LP, Format.SINGLE);
        assertThat(facets.minYear()).isEqualTo(1954);
        assertThat(facets.maxYear()).isEqualTo(2018);
    }

    @Test
    void facetOrderDoesNotDependOnTheOrderTheDatabaseReturns() {
        // Edge case: the collator ignores a zero-width space (a copy-and-paste
        // accident in a label), so "ab" and "a<ZWSP>b" tie on it. Without the
        // tie-breaker their order would follow the unordered SQL result.
        String withZeroWidthSpace = "a​b";
        when(repository.findDistinctStyles()).thenReturn(List.of());
        when(repository.findDistinctFormats()).thenReturn(List.of());
        when(repository.findYearRange()).thenReturn(new YearRange(null, null));

        when(repository.findDistinctLabels()).thenReturn(List.of(withZeroWidthSpace, "ab"));
        List<String> oneOrder = service.facets().labels();
        when(repository.findDistinctLabels()).thenReturn(List.of("ab", withZeroWidthSpace));
        List<String> otherOrder = service.facets().labels();

        assertThat(oneOrder).containsExactly("ab", withZeroWidthSpace);
        assertThat(otherOrder).isEqualTo(oneOrder);
    }

    @Test
    void emptyCatalogueHasEmptyFacetsAndNoYears() {
        when(repository.findDistinctLabels()).thenReturn(List.of());
        when(repository.findDistinctStyles()).thenReturn(List.of());
        when(repository.findDistinctFormats()).thenReturn(List.of());
        when(repository.findYearRange()).thenReturn(new YearRange(null, null));

        CatalogueFacets facets = service.facets();

        assertThat(facets.labels()).isEmpty();
        assertThat(facets.styles()).isEmpty();
        assertThat(facets.formats()).isEmpty();
        assertThat(facets.minYear()).isNull();
        assertThat(facets.maxYear()).isNull();
    }

    private Pageable requestedPageable(int page, Integer size) {
        when(repository.findMatching(any(RecordFilter.class), any(Pageable.class))).thenReturn(Page.empty());
        service.listRecords(RecordFilter.NONE, null, page, size);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findMatching(eq(RecordFilter.NONE), captor.capture());
        return captor.getValue();
    }
}
