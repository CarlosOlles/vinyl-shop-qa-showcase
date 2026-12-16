package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.service.CatalogueFacets;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The filter values that exist in the catalogue, for the frontend's filter
 * controls ({@code GET /api/records/facets}, issue #10). The API's own type, so the
 * JSON shape does not follow the service's by accident.
 *
 * <p>{@code minYear} and {@code maxYear} are {@code null} only when the catalogue is
 * empty; they are always present (docs/api-conventions.md, section 2).
 */
@Schema(name = "Facets", description = "The filter values that exist in the catalogue.")
public record FacetsDto(
        @ArraySchema(
                schema = @Schema(example = "Blue Note"),
                arraySchema = @Schema(
                        requiredMode = REQUIRED,
                        description = "Distinct labels, sorted alphabetically; empty when the catalogue is."))
        List<String> labels,
        @ArraySchema(
                schema = @Schema(example = "Jazz"),
                arraySchema = @Schema(
                        requiredMode = REQUIRED,
                        description = "Distinct styles, sorted alphabetically; empty when the catalogue is."))
        List<String> styles,
        @ArraySchema(arraySchema = @Schema(
                requiredMode = REQUIRED,
                description = "Formats that at least one record has, sorted by name."))
        List<Format> formats,
        @Schema(
                requiredMode = REQUIRED,
                nullable = true,
                description = "Earliest release year in the catalogue; null when it is empty.",
                example = "1954")
        @Nullable Integer minYear,
        @Schema(
                requiredMode = REQUIRED,
                nullable = true,
                description = "Latest release year in the catalogue; null when it is empty.",
                example = "2018")
        @Nullable Integer maxYear) {

    public static FacetsDto from(CatalogueFacets facets) {
        return new FacetsDto(
                facets.labels(), facets.styles(), facets.formats(), facets.minYear(), facets.maxYear());
    }
}
