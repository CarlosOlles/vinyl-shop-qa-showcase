package io.github.carlosolles.vinylshop.controller;

import io.github.carlosolles.vinylshop.controller.dto.PageResponse;
import io.github.carlosolles.vinylshop.controller.dto.RecordDetailDto;
import io.github.carlosolles.vinylshop.controller.dto.RecordDto;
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
 * The catalogue: {@code /api/records} and one record, {@code /api/records/{id}}.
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
            summary = "List the catalogue, one page at a time",
            description = "Records in catalogue order (by id: the order they were added). "
                    + "A page past the last one is not an error: it is empty and still carries the totals. "
                    + "Pagination rules: docs/api-conventions.md, section 5.")
    @ApiResponse(responseCode = "200", description = "The requested page.")
    @ApiResponse(
            responseCode = "400",
            description = "page or size is not a number, page is negative or size is below 1.",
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
            @Nullable Integer size) {
        return PageResponse.from(catalogue.listRecords(page, size), RecordDto::from);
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
