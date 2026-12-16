package io.github.carlosolles.vinylshop.repository;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * The guarantees of the seed catalogue ({@code V3__seed_catalogue.sql}) that the
 * later tasks and every test layer build on.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}) on a real PostgreSQL,
 * reading the seed through the entity mapping.
 *
 * <p><b>Risk covered:</b> someone edits the seed and silently removes the edge
 * case a later test depends on (the only accented artist, the stock-1 row, a
 * year on a filter boundary...). That test would then pass for the wrong reason
 * or fail far from the cause; this one fails here and names the lost guarantee.
 * It also proves every seed row maps to the entity (e.g. no format the enum lacks).
 *
 * <p><b>Why this layer:</b> the seed only exists once Flyway has run on the real
 * engine; reading it through the repository also covers the mapping.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked: Flyway, Hibernate and PostgreSQL in
 * Testcontainers ({@link PostgresTestcontainer}). Read-only, inside a rolled-back
 * transaction.
 */
@DataJpaTest
// Keep the container's datasource instead of looking for an embedded one (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CatalogueSeedDataTest {

    /** Default page size proposed in issue #8 and fixed by Task 15's API conventions. */
    private static final int DEFAULT_PAGE_SIZE = 20;

    @Autowired
    private RecordRepository repository;

    private List<Record> catalogue;

    @BeforeEach
    void loadCatalogue() {
        catalogue = repository.findAll();
    }

    @Test
    void catalogueFillsAtLeastThreePagesAtTheDefaultSize() {
        Page<Record> first = repository.findAll(PageRequest.of(0, DEFAULT_PAGE_SIZE));

        assertThat(first.getTotalElements()).isEqualTo(66);
        assertThat(first.getTotalPages()).isGreaterThanOrEqualTo(3);
        // A partial last page catches off-by-one errors that a round total hides.
        assertThat(first.getTotalElements() % DEFAULT_PAGE_SIZE).isNotZero();
    }

    @Test
    void seedIdsAreDeterministic() {
        // Detail tests and E2E cases may address seed rows by id: the first row of
        // V3 must be id 1 on every fresh database.
        Record first = repository.findById(1L).orElseThrow();

        assertThat(first.getArtist()).isEqualTo("Miles Davis");
        assertThat(first.getTitle()).isEqualTo("Kind of Blue");
    }

    @Test
    void oneStyleHasMoreRecordsThanFitOnOnePage() {
        // Filtered pagination (Task 19) needs a filter that spans several pages.
        assertThat(catalogue).filteredOn(r -> r.getStyle().equals("Jazz")).hasSizeGreaterThan(DEFAULT_PAGE_SIZE);
    }

    @Test
    void accentsAndTildeArePresentForUnaccentSearch() {
        assertThat(artists()).contains("Camarón de la Isla", "Juan Peña \"El Lebrijano\"", "Niña Pastori");
    }

    @Test
    void specialCharactersArePresentForLiteralSearch() {
        // Slash, apostrophe and percent must be matched literally by the search
        // (Task 20); "%" in particular is a LIKE wildcard if not escaped.
        assertThat(artists()).contains("AC/DC", "Guns N' Roses");
        assertThat(catalogue).extracting(Record::getTitle).contains("100% Colombian");
    }

    @Test
    void yearsSitOnAndJustOutsideTheFilterBoundaries() {
        // Issue #10: the range 1970-1980 is inclusive, so the seed needs rows on
        // both bounds and on the years just outside them.
        Set<Integer> years = catalogue.stream().map(Record::getYear).collect(Collectors.toSet());

        assertThat(years).contains(1969, 1970, 1975, 1980, 1981);
    }

    @Test
    void sameArtistAppearsOnSeveralLabels() {
        Set<String> milesDavisLabels = catalogue.stream()
                .filter(r -> r.getArtist().equals("Miles Davis"))
                .map(Record::getLabel)
                .collect(Collectors.toSet());

        assertThat(milesDavisLabels).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void soldOutAndLastCopyRecordsExist() {
        assertThat(catalogue).extracting(Record::getStock).contains(0, 1);
    }

    @Test
    void everyFormatIsRepresented() {
        assertThat(catalogue).extracting(Record::getFormat).contains(Format.values());
    }

    @Test
    void pricesKeepTwoDecimalsIncludingTrailingZeros() {
        // "19.90" must not come back as "19.9": the API contract formats prices
        // with exactly two decimals.
        assertThat(catalogue).allSatisfy(r -> assertThat(r.getPrice().scale()).isEqualTo(2));
        assertThat(catalogue).extracting(r -> r.getPrice().toString()).contains("19.90", "25.00");
    }

    private Set<String> artists() {
        return catalogue.stream().map(Record::getArtist).collect(Collectors.toSet());
    }
}
