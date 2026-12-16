package io.github.carlosolles.vinylshop.repository;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import io.github.carlosolles.vinylshop.support.TestDataBuilders.RecordBuilder;
import java.math.BigDecimal;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Mapping of {@link Record} and the constraints of the {@code record} table.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}: JPA, Flyway and the
 * repositories only, no web layer), on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> an entity that drifts from the Flyway schema (Hibernate
 * runs with {@code ddl-auto: validate}, so the slice would not start), a price
 * that loses its scale or precision on the way to {@code numeric(10,2)}, a format
 * stored as an ordinal instead of its name, and a database that accepts data the
 * catalogue must never hold (negative price or stock, unknown format, blank text,
 * impossible year).
 *
 * <p><b>Why this layer:</b> the rules are check constraints and column types in
 * PostgreSQL; only the real engine can prove they exist and fire. A unit test of
 * the entity would see none of them, and H2 would accept different SQL (ADR 0001).
 *
 * <p><b>Real vs mocked:</b> everything is real: Flyway applies V1 to V3 on the
 * PostgreSQL container ({@link PostgresTestcontainer}), Hibernate maps the entity
 * and Spring Data translates the driver's errors. Nothing is mocked. Each test runs
 * in a transaction that is rolled back, so the seed rows are never changed
 * (cleanup rule in {@code TestDataBuilders}).
 */
@DataJpaTest
// Keep the container's datasource: by default the slice would look for an
// embedded database instead, and there is none (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class RecordRepositoryTest {

    @Autowired
    private RecordRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void savedRecordIsReadBackWithEveryField() {
        Record saved = repository.saveAndFlush(aRecord()
                .withArtist("Camarón de la Isla")
                .withTitle("Test Title")
                .withYear(1979)
                .withLabel("Test Label")
                .withStyle("Flamenco")
                .withFormat(Format.EP)
                .withPrice("19.90")
                .withStock(1)
                .build());
        // Without clearing, findById would return the same Java object from the
        // persistence context and prove nothing about the database round trip.
        entityManager.clear();

        Record found = repository.findById(saved.getId()).orElseThrow();

        assertThat(found.getId()).isNotNull();
        assertThat(found.getArtist()).isEqualTo("Camarón de la Isla");
        assertThat(found.getTitle()).isEqualTo("Test Title");
        assertThat(found.getYear()).isEqualTo(1979);
        assertThat(found.getLabel()).isEqualTo("Test Label");
        assertThat(found.getStyle()).isEqualTo("Flamenco");
        assertThat(found.getFormat()).isEqualTo(Format.EP);
        assertThat(found.getStock()).isEqualTo(1);
        // toString, not compareTo: the scale is part of the contract ("19.90",
        // never "19.9"), see the serialisation bug planned for v2.
        assertThat(found.getPrice().toString()).isEqualTo("19.90");
    }

    @Test
    void formatIsStoredByNameNotOrdinal() {
        // An ordinal would silently remap every row if the enum were reordered.
        Record saved = repository.saveAndFlush(aRecord().withFormat(Format.SINGLE).build());

        assertThat(jdbc.queryForObject("SELECT format FROM record WHERE id = ?", String.class, saved.getId()))
                .isEqualTo("SINGLE");
    }

    @Test
    void priceIsRoundedToTwoDecimalsByTheColumn() {
        // Edge case: numeric(10,2) rounds extra decimals half away from zero
        // instead of rejecting them, so 10.005 is stored as 10.01. Services must
        // round before saving if they need another rule (Task 21 uses HALF_EVEN).
        Record saved = repository.saveAndFlush(aRecord().withPrice("10.005").build());
        entityManager.clear();

        assertThat(repository.findById(saved.getId()).orElseThrow().getPrice())
                .isEqualByComparingTo("10.01");
    }

    @Test
    void zeroPriceAndZeroStockAreAllowed() {
        // Lower bounds are inclusive: a free promo record and a sold-out record are valid.
        Record saved = repository.saveAndFlush(aRecord().withPrice("0.00").withStock(0).build());

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void largestPriceTheColumnHoldsIsAccepted() {
        Record saved = repository.saveAndFlush(aRecord().withPrice("99999999.99").build());
        entityManager.clear();

        assertThat(repository.findById(saved.getId()).orElseThrow().getPrice())
                .isEqualByComparingTo(new BigDecimal("99999999.99"));
    }

    static Stream<Arguments> invalidRecords() {
        return Stream.of(
                invalid("negative price", b -> b.withPrice("-0.01"), "record_price_non_negative"),
                invalid("negative stock", b -> b.withStock(-1), "record_stock_non_negative"),
                invalid("year below 1900", b -> b.withYear(1899), "record_year_range"),
                invalid("year above 2100", b -> b.withYear(2101), "record_year_range"),
                invalid("blank artist", b -> b.withArtist("   "), "record_artist_not_blank"),
                invalid("empty title", b -> b.withTitle(""), "record_title_not_blank"),
                invalid("blank label", b -> b.withLabel(" "), "record_label_not_blank"),
                invalid("blank style", b -> b.withStyle(" "), "record_style_not_blank"),
                invalid("price beyond numeric(10,2)", b -> b.withPrice("100000000.00"), "numeric field overflow"),
                invalid("artist longer than 200", b -> b.withArtist("a".repeat(201)), "character varying(200)"),
                invalid("missing artist", b -> b.withArtist(null), "\"artist\""),
                invalid("missing title", b -> b.withTitle(null), "\"title\""),
                invalid("missing label", b -> b.withLabel(null), "\"label\""),
                invalid("missing style", b -> b.withStyle(null), "\"style\""),
                invalid("missing format", b -> b.withFormat(null), "\"format\""),
                invalid("missing price", b -> b.withPrice((BigDecimal) null), "\"price\""));
    }

    private static Arguments invalid(String name, UnaryOperator<RecordBuilder> change, String expectedInError) {
        return Arguments.of(name, change, expectedInError);
    }

    @ParameterizedTest(name = "{0} is rejected")
    @MethodSource("invalidRecords")
    void databaseRejectsInvalidRecords(String name, UnaryOperator<RecordBuilder> change, String expectedInError) {
        Record invalid = change.apply(aRecord()).build();

        // The message must name the rule that fired; otherwise a different
        // violation (or a constraint that no longer exists) would pass unnoticed.
        assertThatThrownBy(() -> repository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(expectedInError);
    }

    @Test
    void unknownFormatIsRejectedEvenWhenWrittenWithoutTheEntity() {
        // The enum cannot hold an unknown value, so only SQL can reach this case:
        // a manual insert (e.g. from Neon's SQL editor) must not store a format
        // the application would later fail to read.
        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO record (artist, title, year, label, style, format, price, stock)"
                                + " VALUES ('A', 'T', 2000, 'L', 'S', '8-track', 1.00, 1)"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("record_format_known");
    }
}
