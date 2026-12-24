package io.github.carlosolles.vinylshop.domain;

import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Prepares the free-text search term {@code q} of {@code GET /api/records} (Task 20,
 * issue #11).
 *
 * <p>{@link #normalise(String)} cleans what the person typed: surrounding
 * whitespace removed, runs of whitespace inside collapsed to one space, and a term
 * with nothing left becomes {@code null}, "no search" (D9).
 *
 * <p>Case and accents are deliberately <em>not</em> handled here: the query
 * applies PostgreSQL's {@code lower(unaccent(...))} to the column and to the term
 * alike, so both sides go through the same function (a Java
 * {@code toLowerCase} or {@code Normalizer} could fold some characters
 * differently from the database).
 */
public final class SearchTermNormaliser {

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
}
