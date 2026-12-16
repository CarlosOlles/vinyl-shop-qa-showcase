package io.github.carlosolles.vinylshop.service;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * The catalogue's pagination rules: default page size, the cap, the catalogue
 * order and the page too far out for JPA; and the lookup of one record by id.
 *
 * <p><b>Layer:</b> unit (plain JUnit + Mockito, no Spring context, no database).
 *
 * <p><b>Risk covered:</b> a wrong default or cap (issue #8: default 20, maximum
 * 100, larger sizes capped rather than rejected), an order without a unique
 * tie-breaker (pages would overlap or skip records), and a huge page number that
 * crashes with a 500 instead of answering an empty page; an unknown record id
 * that does not end as the 404 exception, or whose message does not name the id.
 *
 * <p><b>Why this layer:</b> these are decisions made in the service before any
 * query runs, so the repository call it builds is the thing to check. PIT mutates
 * {@code service} with unit tests only (Task 33), so each rule needs a test here;
 * {@code CatalogueServiceIntegrationTest} proves the same paging against PostgreSQL.
 *
 * <p><b>Real vs mocked:</b> the service is real; {@link RecordRepository} is a
 * Mockito mock that records the {@link Pageable} it receives.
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

    @Test
    void returnsThePageTheRepositoryFound() {
        Record record = aRecord().build();
        Page<Record> found = new PageImpl<>(List.of(record));
        when(repository.findAll(any(Pageable.class))).thenReturn(found);

        assertThat(service.listRecords(0, 5)).isSameAs(found);
    }

    @Test
    void pageWhoseOffsetDoesNotFitAnIntIsEmptyWithTheRealTotals() {
        // Edge case: JPA's setFirstResult takes an int, and Spring Data throws when
        // page * size is larger, which would surface as a 500. Such a page is past
        // the last one, so it must answer like one: empty, with the totals.
        when(repository.count()).thenReturn(66L);

        Page<Record> page = service.listRecords(Integer.MAX_VALUE, 100);

        verify(repository, never()).findAll(any(Pageable.class));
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
        when(repository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        service.listRecords(Integer.MAX_VALUE, 1);

        verify(repository, never()).count();
        verify(repository).findAll(any(Pageable.class));
    }

    @Test
    void offsetJustAboveIntMaxSkipsTheQuery() {
        // Smallest offset past the int range: (2^31-1) * 2.
        when(repository.count()).thenReturn(0L);

        Page<Record> page = service.listRecords(Integer.MAX_VALUE, 2);

        verify(repository, never()).findAll(any(Pageable.class));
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

    private Pageable requestedPageable(int page, Integer size) {
        when(repository.findAll(any(Pageable.class))).thenReturn(Page.empty());
        service.listRecords(page, size);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        return captor.getValue();
    }
}
