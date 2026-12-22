package io.github.carlosolles.vinylshop.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The search-term rules of {@link SearchTermNormaliser} (issue #11): what is left of
 * what the person typed, when that counts as "no search", and the {@code LIKE}
 * pattern built from it.
 *
 * <p><b>Layer:</b> unit (plain JUnit, no Spring, no database).
 *
 * <p><b>Risk covered:</b> padding or doubled spaces that make a search miss
 * ({@code "  camaron  "}, {@code "camaron   de la isla"}); a blank term searched
 * literally instead of returning the whole catalogue (D9); a {@code %} or
 * {@code _} in the term acting as a wildcard, so {@code 100%} or {@code _} would
 * match almost everything; an unescaped backslash swallowing the character after it.
 *
 * <p><b>Why this layer:</b> string handling in plain Java; PIT mutates
 * {@code domain} with unit tests only (Task 33). Case, accents and what the
 * pattern matches in PostgreSQL are {@code RecordSearchTest}'s job.
 *
 * <p><b>Real vs mocked:</b> nothing to mock.
 */
class SearchTermNormaliserTest {

    @ParameterizedTest(name = "''{0}'' -> ''{1}''")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        "camaron              | camaron",
        // Surrounding whitespace, on either side or both.
        "\"   camaron   \"    | camaron",
        "\"camaron \"         | camaron",
        // Inner runs collapse to one space; a single space is kept.
        "\"camaron   de  la isla\" | camaron de la isla",
        "\"miles davis\"      | miles davis",
        // Case, accents and punctuation are left alone: the database folds case and
        // accents, and punctuation must match literally.
        "CAMARÓN              | CAMARÓN",
        "AC/DC                | AC/DC",
        "\"Guns N' Roses\"    | Guns N' Roses",
        "100%                 | 100%"
    })
    void trimsAndCollapsesWhitespace(String raw, String normalised) {
        assertThat(SearchTermNormaliser.normalise(raw)).isEqualTo(normalised);
    }

    @org.junit.jupiter.api.Disabled
    @Test
    void tabsNewlinesAndNonBreakingSpacesCountAsSpaces() {
        // Edge case: a term pasted from a web page can carry a non-breaking space
        // (U+00A0), which Java's ASCII-only \s and String.trim() would both keep.
        assertThat(SearchTermNormaliser.normalise("\tcamaron\u00A0de\nla\r\nisla\u00A0"))
                .isEqualTo("camaron de la isla");
    }

    @ParameterizedTest(name = "''{0}'' is no search")
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t", " \n ", "\u00A0"})
    void absentEmptyOrBlankIsNoSearch(String raw) {
        // D9: no search term, so the whole catalogue (still filtered).
        assertThat(SearchTermNormaliser.normalise(raw)).isNull();
    }

    @ParameterizedTest(name = "''{0}'' -> pattern ''{1}''")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        "camaron   | %camaron%",
        "AC/DC     | %AC/DC%",
        "'         | %'%",
        // The LIKE wildcards and the escape character are escaped, so each matches
        // itself only.
        "100%      | %100\\%%",
        "_         | %\\_%",
        "a_b%c     | %a\\_b\\%c%",
        "\\        | %\\\\%",
        "\"\\%\"   | %\\\\\\%%"
    })
    void containsPatternEscapesTheWildcards(String term, String pattern) {
        assertThat(SearchTermNormaliser.containsPattern(term)).isEqualTo(pattern);
    }

    @Test
    void escapeCharacterIsABackslash() {
        // The specification passes this to LIKE ... ESCAPE; the patterns above assume it.
        assertThat(SearchTermNormaliser.LIKE_ESCAPE).isEqualTo('\\');
    }
}
