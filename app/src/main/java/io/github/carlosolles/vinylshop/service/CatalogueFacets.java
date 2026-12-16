package io.github.carlosolles.vinylshop.service;

import io.github.carlosolles.vinylshop.domain.Format;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The filter values that exist in the catalogue (issue #10, "Filter options come
 * from the catalogue"): what {@code GET /api/records/facets} returns.
 *
 * @param labels distinct labels, sorted ({@link CatalogueService#FACET_ORDER})
 * @param styles distinct styles, sorted the same way
 * @param formats distinct formats present in the catalogue, sorted by name
 * @param minYear earliest release year, {@code null} when the catalogue is empty
 * @param maxYear latest release year, {@code null} when the catalogue is empty
 */
public record CatalogueFacets(
        List<String> labels,
        List<String> styles,
        List<Format> formats,
        @Nullable Integer minYear,
        @Nullable Integer maxYear) {}
