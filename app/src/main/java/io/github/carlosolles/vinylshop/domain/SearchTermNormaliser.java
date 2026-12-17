package io.github.carlosolles.vinylshop.domain;

import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Prepares the free-text search term {@code q} of {@code GET /api/records} (Task 20,
 * issue #11).
 *
 * <p>Two steps, kept apart because they happen at different times:
 * <ol>
 *   <li>{@link #normalise(String)} cleans what the person typed: surrounding
 *       whitespace removed, runs of whitespace inside collapsed to one space, and a
 *       term with nothing left becomes {@code null}, "no search" (D9).</li>
 *   <li>{@link #containsPattern(String)} turns a normalised term into a SQL
 *       {@code LIKE} pattern that matches it anywhere in a value, with the
 *       wildcards {@code %} and {@code _} (and the escape character itself)
 *       escaped, so they match literally: searching {@code 100%} must not mean
 *       "100 followed by anything".</li>
 * </ol>
 *
 * <p>Case and accents are deliberately <em>not</em> handled here: the query
 * applies PostgreSQL's {@code lower(unaccent(...))} to the column and to the term
 * alike, so both sides go through the same function (a Java
 * {@code toLowerCase} or {@code Normalizer} could fold some characters
 * differently from the database).
 */
public final class SearchTermNormaliser {

    /** The escape character of the {@code LIKE} patterns this class builds. */
    public static final char LIKE_ESCAPE = '\\';

    /**
     * Any Unicode whitespace, not only ASCII: a non-breaking space pasted from a web
     * page or a tab must separate words like a plain space does.
     */
    private static final Pattern WHITESPACE_RUN = Pattern.compile("(?U)\\s+");

    private SearchTermNormaliser() {}

    /**
     * The term with surrounding whitespace removed and inner runs of whitespace
     * collapsed to one space, or {@code null} when it is absent, empty or blank:
     * no search, the whole catalogue (D9).
     */
    public static @Nullable String normalise(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String collapsed = WHITESPACE_RUN.matcher(raw).replaceAll(" ").strip();
        return collapsed.isEmpty() ? null : collapsed;
    }

    /**
     * A {@code LIKE} pattern, to be used with {@link #LIKE_ESCAPE} as the escape
     * character, that matches any value containing {@code term} literally.
     *
     * @param term a term already {@linkplain #normalise(String) normalised}
     */
    public static String containsPattern(String term) {
        StringBuilder pattern = new StringBuilder(term.length() + 2).append('%');
        for (char c : term.toCharArray()) {
            // The escape character too: left alone, it would escape the character
            // after it instead of matching itself.
            if (c == LIKE_ESCAPE || c == '%' || c == '_') {
                pattern.append(LIKE_ESCAPE);
            }
            pattern.append(c);
        }
        return pattern.append('%').toString();
    }
}
