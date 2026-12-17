package io.github.carlosolles.vinylshop.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The value rules of {@link RecordFilter}: a blank search term, label or style
 * means "not filtered", the search term is kept normalised, and when a year
 * range counts as being in the wrong order.
 *
 * <p><b>Layer:</b> unit (plain JUnit, no Spring, no database).
 *
 * <p><b>Risk covered:</b> an HTML form's "any" option ({@code label=}) turned into
 * a filter on the empty label, which matches nothing, or {@code q=} into a search
 * for nothing; a label or style trimmed or changed, which would make the exact
 * match miss; equal or open-ended year bounds
 * treated as the wrong order, or a reversed range let through (issue #10); a
 * padded search term kept as sent (issue #11).
 *
 * <p><b>Why this layer:</b> the rules are plain Java in the domain record; PIT
 * mutates {@code domain} with unit tests only (Task 33). What each filter matches
 * in SQL is {@code RecordFilterTest}'s job.
 *
 * <p><b>Real vs mocked:</b> nothing to mock.
 */
class RecordFilterRulesTest {

    @ParameterizedTest(name = "q/label/style ''{0}'' means no filter")
    @ValueSource(strings = {"", " ", "\t", "  \n "})
    void blankTextMeansNotFiltered(String blank) {
        RecordFilter filter = new RecordFilter(blank, null, null, blank, blank, null);

        assertThat(filter.searchTerm()).isNull();
        assertThat(filter.label()).isNull();
        assertThat(filter.style()).isNull();
        assertThat(filter).isEqualTo(RecordFilter.NONE);
    }

    @Test
    void textIsKeptExactlyAsSent() {
        // Exact match: surrounding spaces and case are part of the value, never
        // normalised (a label from the facets matches; anything else does not).
        RecordFilter filter = new RecordFilter(null, null, null, " Blue Note", "jazz", null);

        assertThat(filter.label()).isEqualTo(" Blue Note");
        assertThat(filter.style()).isEqualTo("jazz");
    }

    @Test
    void searchTermIsKeptNormalised() {
        // Unlike label and style, q is free text: padding and doubled spaces are
        // dropped (SearchTermNormaliserTest has the details), so two spellings of the
        // same search are the same filter.
        RecordFilter filter = new RecordFilter("  miles \t davis ", null, null, null, null, null);

        assertThat(filter.searchTerm()).isEqualTo("miles davis");
        assertThat(filter).isEqualTo(new RecordFilter("miles davis", null, null, null, null, null));
    }

    @Test
    void noneHasNoFilterSet() {
        assertThat(RecordFilter.NONE.searchTerm()).isNull();
        assertThat(RecordFilter.NONE.yearFrom()).isNull();
        assertThat(RecordFilter.NONE.yearTo()).isNull();
        assertThat(RecordFilter.NONE.label()).isNull();
        assertThat(RecordFilter.NONE.style()).isNull();
        assertThat(RecordFilter.NONE.format()).isNull();
    }

    @ParameterizedTest(name = "yearFrom={0}, yearTo={1} -> wrong order: {2}")
    @CsvSource({
        "1990, 1980, true",
        // Boundary: one year apart is already wrong, equal bounds are a valid range.
        "1976, 1975, true",
        "1975, 1975, false",
        "1970, 1980, false",
        // A single bound, or none, has no order to break.
        "1990, , false",
        ", 1980, false",
        ", , false"
    })
    void yearsAreInTheWrongOrderOnlyWhenFromIsAfterTo(Integer yearFrom, Integer yearTo, boolean wrongOrder) {
        assertThat(new RecordFilter(null, yearFrom, yearTo, null, null, null).hasYearsInWrongOrder())
                .isEqualTo(wrongOrder);
    }
}
