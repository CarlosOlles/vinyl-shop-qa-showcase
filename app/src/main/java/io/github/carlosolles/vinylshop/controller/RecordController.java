package io.github.carlosolles.vinylshop.controller;

import io.github.carlosolles.vinylshop.controller.dto.FacetsDto;
import io.github.carlosolles.vinylshop.controller.dto.PageResponse;
import io.github.carlosolles.vinylshop.controller.dto.RecordDetailDto;
import io.github.carlosolles.vinylshop.controller.dto.RecordDto;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.RecordSort;
import io.github.carlosolles.vinylshop.service.CatalogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The catalogue: {@code /api/records} (filtered, sorted and paginated), one record,
 * {@code /api/records/{id}}, and the filter values that exist,
 * {@code /api/records/facets}.
 *
 * <p>The {@code @Min} constraints are checked by Spring MVC's built-in method
 * validation (no {@code @Validated} on the class: that would switch to AOP
 * validation, whose {@code ConstraintViolationException} would end as a 500).
 * Their messages are literal English sentences, not the default message keys,
 * because Hibernate Validator translates the defaults into the request's
 * {@code Accept-Language}, and every {@code detail} is English
 * (docs/api-conventions.md, section 7).
 */
@RestController
@RequestMapping(path = "/api/records", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Catalogue", description = "Records on sale.")
public class RecordController {

    private final CatalogueService catalogue;

    public RecordController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping
    @Operation(
            summary = "List the catalogue, searched, filtered and sorted, one page at a time",
            description = "Records in the order of sort or, without it, in the order they were added (by id). "
                    + "The search (q) and the filters are optional and combine with AND, and with pagination; "
                    + "the totals count the matching records only. "
                    + "A page past the last one, or a search or filters that nothing matches, is not an error: "
                    + "the page is empty and still carries the totals. "
                    + "Rules: docs/api-conventions.md, sections 5, 6 and 10.")
    @ApiResponse(responseCode = "200", description = "The requested page.")
    @ApiResponse(
            responseCode = "400",
            description = "page, size, yearFrom or yearTo is not an integer, page is negative, size is below 1, "
                    + "format is not one of the formats, sort is not one of the orders, "
                    + "or yearFrom is greater than yearTo.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<RecordDto> listRecords(
            @Parameter(
                    description = "Zero-based page number.",
                    schema = @Schema(type = "integer", format = "int32", minimum = "0", defaultValue = "0"))
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "must be greater than or equal to 0")
            int page,
            @Parameter(
                    description = "Records per page. Values above "
                            + CatalogueService.MAX_PAGE_SIZE
                            + " are capped to "
                            + CatalogueService.MAX_PAGE_SIZE
                            + "; the response's size states the size used.",
                    schema = @Schema(type = "integer", format = "int32", minimum = "1",
                            defaultValue = "" + CatalogueService.DEFAULT_PAGE_SIZE))
            @RequestParam(required = false)
            @Min(value = 1, message = "must be greater than or equal to 1")
            @Nullable Integer size,
            @Parameter(
                    description = "Free-text search: records whose artist or title contains this text, "
                            + "ignoring case and accents (camaron finds Camarón). Surrounding spaces are "
                            + "ignored and inner runs of spaces count as one; % and _ match literally. "
                            + "Empty or blank means no search: the whole catalogue, still filtered.",
                    example = "camaron",
                    schema = @Schema(type = "string"))
            @RequestParam(required = false)
            @Nullable String q,
            @Parameter(
                    description = "Only records released in this year or later (inclusive). "
                            + "Must not be greater than yearTo.",
                    example = "1970",
                    schema = @Schema(type = "integer", format = "int32"))
            @RequestParam(required = false)
            @Nullable Integer yearFrom,
            @Parameter(
                    description = "Only records released in this year or earlier (inclusive).",
                    example = "1980",
                    schema = @Schema(type = "integer", format = "int32"))
            @RequestParam(required = false)
            @Nullable Integer yearTo,
            @Parameter(
                    description = "Only records on this label: an exact, case-sensitive match, so use a value "
                            + "from /api/records/facets. Empty means no label filter.",
                    example = "Blue Note",
                    schema = @Schema(type = "string"))
            @RequestParam(required = false)
            @Nullable String label,
            @Parameter(
                    description = "Only records of this style: an exact, case-sensitive match, so use a value "
                            + "from /api/records/facets. Empty means no style filter.",
                    example = "Jazz",
                    schema = @Schema(type = "string"))
            @RequestParam(required = false)
            @Nullable String style,
            @Parameter(
                    description = "Only records in this format (upper case, as listed). Any other value is a 400.",
                    example = "LP",
                    schema = @Schema(implementation = Format.class))
            @RequestParam(required = false)
            @Nullable Format format,
            @Parameter(
                    description = "Order of the records: by price or release year, or the last one added first "
                            + "(NEWEST). Records with the same price or year go in the order they were added. "
                            + "It never changes which records match. Empty means the default order; "
                            + "any other value is a 400.",
                    example = "LOWEST_PRICE",
                    schema = @Schema(implementation = RecordSort.class))
            @RequestParam(required = false)
            @Nullable RecordSort sort) {
        RecordFilter filter = new RecordFilter(q, yearFrom, yearTo, label, style, format);
        return PageResponse.from(catalogue.listRecords(filter, sort, page, size), RecordDto::from);
    }

    /**
     * The filter values that exist. A literal path, which Spring MVC prefers over
     * the {@code /{id}} pattern, so {@code facets} is never read as a (malformed)
     * record id.
     */
    @GetMapping("/facets")
    @Operation(
            summary = "List the filter values that exist in the catalogue",
            description = "Distinct labels, styles and formats, each sorted, and the earliest and latest "
                    + "release year, for the catalogue's filter controls. Always the whole catalogue: "
                    + "not narrowed by any filter.")
    @ApiResponse(responseCode = "200", description = "The facets.")
    public FacetsDto facets() {
        return FacetsDto.from(catalogue.facets());
    }

    /**
     * One record. An id that is not a 64-bit integer ({@code abc}, {@code 1.5}, a
     * number too large for a {@code long}) fails conversion and Spring MVC answers
     * 400; an id no record has is a {@code ResourceNotFoundException} from the
     * service, a 404 (docs/api-conventions.md, section 3).
     */
    @GetMapping("/{id}")
    @Operation(
            summary = "Get one record with every field",
            description = "Ids are 64-bit integers. An id that is not one is a 400; "
                    + "an id no record has (0 and negative ids included) is a 404.")
    @ApiResponse(responseCode = "200", description = "The record.")
    @ApiResponse(
            responseCode = "400",
            description = "id is not a 64-bit integer.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "No record has this id.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public RecordDetailDto getRecord(
            @Parameter(description = "Record id.", example = "42")
            @PathVariable long id) {
        return RecordDetailDto.from(catalogue.getRecord(id));
    }
}
