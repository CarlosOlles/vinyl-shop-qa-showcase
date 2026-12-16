package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * The API's page envelope (docs/api-conventions.md, section 5; ADR 0008).
 *
 * <p>Spring Data's {@code Page} is not serialised as it is: its JSON is not a stable
 * format and would tie the contract to the Spring Data version.
 *
 * @param <T> the item type
 */
@Schema(description = "One page of a collection.")
public record PageResponse<T>(
        @Schema(
                requiredMode = REQUIRED,
                description = "The items of this page, in the collection's order; empty when there are none.")
        List<T> content,
        @Schema(requiredMode = REQUIRED, description = "Page number returned, zero-based.", example = "0") int page,
        @Schema(requiredMode = REQUIRED, description = "Page size used, after the default and the cap.", example = "20") int size,
        @Schema(requiredMode = REQUIRED, description = "Items across all pages.", example = "66") long totalElements,
        @Schema(requiredMode = REQUIRED, description = "Number of pages at this size; 0 when there are no items.", example = "4")
        int totalPages) {

    /** Builds the envelope from a Spring Data page, mapping each item. */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<? super E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().<T>map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
