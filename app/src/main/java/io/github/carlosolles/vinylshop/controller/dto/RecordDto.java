package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A record as the API shows it in the catalogue list.
 *
 * <p>The API's own type, not the JPA entity: the JSON shape is a contract (Pact and
 * the OpenAPI baseline freeze it), so a change to the entity must not change it by
 * accident.
 *
 * @param price a decimal string with exactly two decimals ({@code "19.90"}), never
 *     a JSON number (docs/api-conventions.md, section 4; ADR 0008)
 */
@Schema(name = "Record", description = "A record on sale.")
public record RecordDto(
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
                pattern = PRICE_PATTERN,
                // Not "19.90": swagger-core would publish it as "19.9" (no trailing zero).
                example = "18.95")
        String price,
        @Schema(requiredMode = REQUIRED, description = "Copies in stock; 0 means sold out.", example = "3") int stock) {

    /** The format every amount of money has in the API: digits, a dot, two decimals. */
    public static final String PRICE_PATTERN = "^\\d+\\.\\d{2}$";

    /** Maps a persisted record; its id must not be {@code null}. */
    public static RecordDto from(Record record) {
        return new RecordDto(
                record.getId(),
                record.getArtist(),
                record.getTitle(),
                record.getYear(),
                record.getLabel(),
                record.getStyle(),
                record.getFormat(),
                money(record.getPrice()),
                record.getStock());
    }

    /**
     * Writes an amount with exactly two decimals. {@code toPlainString} on its own
     * would keep whatever scale the value has ({@code 19.9}, {@code 2E+1}); the
     * column is {@code numeric(10,2)}, so the rounding never changes a stored price.
     */
    static String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_EVEN).toPlainString();
    }
}
