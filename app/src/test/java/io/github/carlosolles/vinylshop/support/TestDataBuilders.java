package io.github.carlosolles.vinylshop.support;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import java.math.BigDecimal;

/**
 * Builders for tests that need data of their own, on top of the seed catalogue
 * ({@code V3__seed_catalogue.sql}). Start from {@link #aRecord()}: every field has a
 * valid default, so a test only sets what its case is about and the rest cannot
 * hide a second reason for the result.
 *
 * <p><b>Cleanup rule (every test, every layer):</b>
 * <ol>
 *   <li>Tests never modify or delete seed rows. Every layer (integration, contract,
 *       API E2E, Playwright) relies on them being exactly as V3 defines them.</li>
 *   <li>Data a test creates is gone when the test ends. In {@code @DataJpaTest}
 *       and other {@code @Transactional} tests it is rolled back automatically. A
 *       test that commits (e.g. {@code @SpringBootTest} calling the API over HTTP)
 *       deletes what it created in {@code @AfterEach}, by the ids it saved.</li>
 *   <li>Assertions never depend on the order of generated ids beyond the seed
 *       rows, because rolled-back inserts still consume identity values.</li>
 * </ol>
 *
 * <p>The defaults deliberately match no seed value ({@code "Test Artist"},
 * {@code "Test Label"}...), so a search or filter in a test finds the test's own
 * rows only when the test asks for them.
 */
public final class TestDataBuilders {

    private TestDataBuilders() {}

    /** A valid record that is not persisted yet. */
    public static RecordBuilder aRecord() {
        return new RecordBuilder();
    }

    /** Fluent builder for {@link Record}; each call to {@link #build()} returns a new instance. */
    public static final class RecordBuilder {

        private String artist = "Test Artist";
        private String title = "Test Title";
        private int year = 2000;
        private String label = "Test Label";
        private String style = "Test Style";
        private Format format = Format.LP;
        private BigDecimal price = new BigDecimal("19.90");
        private int stock = 5;

        private RecordBuilder() {}

        public RecordBuilder withArtist(String artist) {
            this.artist = artist;
            return this;
        }

        public RecordBuilder withTitle(String title) {
            this.title = title;
            return this;
        }

        public RecordBuilder withYear(int year) {
            this.year = year;
            return this;
        }

        public RecordBuilder withLabel(String label) {
            this.label = label;
            return this;
        }

        public RecordBuilder withStyle(String style) {
            this.style = style;
            return this;
        }

        public RecordBuilder withFormat(Format format) {
            this.format = format;
            return this;
        }

        public RecordBuilder withPrice(String price) {
            return withPrice(price == null ? null : new BigDecimal(price));
        }

        public RecordBuilder withPrice(BigDecimal price) {
            this.price = price;
            return this;
        }

        public RecordBuilder withStock(int stock) {
            this.stock = stock;
            return this;
        }

        public Record build() {
            return new Record(artist, title, year, label, style, format, price, stock);
        }
    }
}
