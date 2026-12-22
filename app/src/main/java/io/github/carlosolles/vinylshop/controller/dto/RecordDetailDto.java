package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One record as the API shows it on its detail page ({@code GET /api/records/{id}}).
 *
 * <p>Today it has the same members as the list item {@link RecordDto}, but it is a
 * separate type on purpose: the list and the detail are two contracts with two
 * consumers (the catalogue page and the detail page, each with its own Pact
 * interactions), so the detail can gain members (a tracklist, a cover) or the list
 * lose some without one changing the other by accident.
 *
 * @param price a decimal string with exactly two decimals ({@code "19.90"}), never
 *     a JSON number (docs/api-conventions.md, section 4; ADR 0008)
 */
@Schema(name = "RecordDetail", description = "Every field of one record.")
public record RecordDetailDto(
        @Schema(requiredMode = REQUIRED, description = "Record id, assigned by the server.", example = "42") long id,
        @Schema(requiredMode = REQUIRED, example = "Miles Davis") String artist,
        @Schema(requiredMode = REQUIRED, example = "Kind of Blue") String title,
        @Schema(requiredMode = REQUIRED, description = "Year of the original release.", example = "1959") int year,
        @Schema(requiredMode = REQUIRED, example = "Columbia") String label,
        @Schema(requiredMode = REQUIRED, example = "Jazz") String style,
        @Schema(requiredMode = REQUIRED) Format format,
        @Schema(
                requiredMode = REQUIRED,
                description = "Price as a decimal string with exactly two decimals; no currency.",
                pattern = RecordDto.PRICE_PATTERN,
                // Not "19.90": swagger-core would publish it as "19.9" (no trailing zero).
                example = "18.95")
        String price,
        @Schema(requiredMode = REQUIRED, description = "Copies in stock; 0 means sold out.", example = "3") int stock) {

    /** Maps a persisted record; its id must not be {@code null}. */
    public static RecordDetailDto from(Record record) {
        return new RecordDetailDto(
                record.getId(),
                record.getArtist(),
                record.getTitle(),
                record.getYear(),
                record.getLabel(),
                record.getStyle(),
                record.getFormat(),
                RecordDto.money(record.getPrice()),
                record.getStock());
    }
}
