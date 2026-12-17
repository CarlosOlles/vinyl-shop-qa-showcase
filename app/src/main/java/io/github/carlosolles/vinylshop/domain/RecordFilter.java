package io.github.carlosolles.vinylshop.domain;

import org.jspecify.annotations.Nullable;

/**
 * The catalogue filters of {@code GET /api/records} (Task 19, issue #10): a year
 * range, a label, a style and a format. Every member is optional ({@code null}
 * means "not filtered"), and the ones that are set combine with AND
 * (docs/api-conventions.md, section 6).
 *
 * <p>Matching rules, applied by {@code RecordSpecifications}:
 * <ul>
 *   <li>{@code yearFrom} and {@code yearTo} are inclusive; either may be set alone.</li>
 *   <li>{@code label}, {@code style} and {@code format} are exact matches, case
 *       included: the client picks them from {@code GET /api/records/facets}, which
 *       returns the values exactly as stored.</li>
 *   <li>A blank {@code label} or {@code style} means "not filtered", like an absent
 *       one: an HTML form sends {@code label=} for its "any" option. (An empty
 *       {@code yearFrom}, {@code yearTo} or {@code format} already arrives as
 *       {@code null}: Spring's converters turn an empty string into {@code null}.)</li>
 * </ul>
 *
 * <p>A range whose bounds are in the wrong order is representable here on purpose,
 * so the service can reject it with a 400 that names both values
 * ({@link #hasYearsInWrongOrder()}).
 */
public record RecordFilter(
        @Nullable Integer yearFrom,
        @Nullable Integer yearTo,
        @Nullable String label,
        @Nullable String style,
        @Nullable Format format) {

    /** No filter: the whole catalogue. */
    public static final RecordFilter NONE = new RecordFilter(null, null, null, null, null);

    public RecordFilter {
        label = blankToNull(label);
        style = blankToNull(style);
    }

    /**
     * Whether both year bounds are set and {@code yearFrom} is after {@code yearTo}.
     * Equal bounds are a valid one-year range.
     */
    public boolean hasYearsInWrongOrder() {
        return yearFrom != null && yearTo != null && yearFrom > yearTo;
    }

    private static @Nullable String blankToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
