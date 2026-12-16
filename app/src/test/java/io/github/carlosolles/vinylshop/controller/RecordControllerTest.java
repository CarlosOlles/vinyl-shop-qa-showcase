package io.github.carlosolles.vinylshop.controller;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.service.CatalogueService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * {@code GET /api/records}: status codes, the JSON of the page envelope and of a
 * record, and the validation of {@code page} and {@code size}.
 * {@code GET /api/records/{id}}: the JSON of the record detail, 404 for an unknown
 * id and 400 for a malformed one (issue #9).
 *
 * <p><b>Layer:</b> integration slice ({@code @WebMvcTest}: Spring MVC with the real
 * DispatcherServlet, Jackson, Bean Validation and {@code GlobalExceptionHandler};
 * no database).
 *
 * <p><b>Risk covered:</b> the envelope or a record serialised in a shape the
 * conventions do not promise (a price as a number or without its trailing zero, a
 * missing total, Spring Data's own {@code Page} JSON); an invalid {@code page} or
 * {@code size} that reaches the service or answers something other than a 400
 * Problem Details naming the parameter (the invalid rows of issue #8); defaults
 * that are not applied when the parameters are left out; a record detail missing a
 * field or with a numeric price, an unknown id answered with anything but a 404
 * Problem Details, and a malformed id ({@code abc}, {@code 1.5}, past
 * {@code Long.MAX_VALUE}) that reaches the service or is not a 400.
 *
 * <p><b>Why this layer:</b> parameter binding, validation and JSON serialisation
 * happen inside Spring MVC; a unit test of the controller method would skip all
 * three, and a database adds nothing to them.
 *
 * <p><b>Real vs mocked:</b> {@link CatalogueService} is a Mockito bean, so each
 * test decides the page or record the service returns (or the 404 it throws) and
 * can check what the controller asked it for. Everything else in the web layer is
 * real.
 */
@WebMvcTest(RecordController.class)
class RecordControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CatalogueService catalogue;

    @Test
    void pageIsSerialisedAsTheApiEnvelope() {
        Record kindOfBlue = persisted(7, aRecord()
                .withArtist("Miles Davis")
                .withTitle("Kind of Blue")
                .withYear(1959)
                .withLabel("Columbia")
                .withStyle("Jazz")
                .withFormat(Format.LP)
                .withPrice(new BigDecimal("25.00"))
                .withStock(0)
                .build());
        Record single = persisted(8, aRecord()
                .withFormat(Format.SINGLE)
                .withPrice(new BigDecimal("19.90"))
                .withStock(1)
                .build());
        when(catalogue.listRecords(1, 2))
                .thenReturn(new PageImpl<>(List.of(kindOfBlue, single), PageRequest.of(1, 2), 66));

        MvcTestResult result = mvc.get().uri("/api/records?page=1&size=2").exchange();

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        // Strict: exactly these members, so a renamed or extra field (Spring Data's
        // "pageable", "sort", "first"...) fails. Prices are strings that keep their
        // trailing zeros: "25.00" and "19.90", not 25 or "19.9" (plan, bug v2).
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "content": [
                    {
                      "id": 7, "artist": "Miles Davis", "title": "Kind of Blue", "year": 1959,
                      "label": "Columbia", "style": "Jazz", "format": "LP", "price": "25.00", "stock": 0
                    },
                    {
                      "id": 8, "artist": "Test Artist", "title": "Test Title", "year": 2000,
                      "label": "Test Label", "style": "Test Style", "format": "SINGLE", "price": "19.90", "stock": 1
                    }
                  ],
                  "page": 1,
                  "size": 2,
                  "totalElements": 66,
                  "totalPages": 33
                }
                """);
    }

    @Test
    void priceWithoutTwoDecimalsIsWrittenWithTwo() {
        // Edge case: a BigDecimal can carry any scale (20, 19.9); the API always
        // writes exactly two decimals.
        Record record = persisted(1, aRecord().withPrice(new BigDecimal("19.9")).build());
        Record whole = persisted(2, aRecord().withPrice(new BigDecimal("20")).build());
        when(catalogue.listRecords(0, null))
                .thenReturn(new PageImpl<>(List.of(record, whole), PageRequest.of(0, 20), 2));

        MvcTestResult result = mvc.get().uri("/api/records").exchange();

        assertThat(result).bodyJson().extractingPath("$.content[0].price").isEqualTo("19.90");
        assertThat(result).bodyJson().extractingPath("$.content[1].price").isEqualTo("20.00");
    }

    @Test
    void withoutParametersAsksForPage0AndTheDefaultSize() {
        when(catalogue.listRecords(0, null)).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        MvcTestResult result = mvc.get().uri("/api/records").exchange();

        assertThat(result).hasStatusOk();
        // The default size is the service's to apply (null = not given), so the
        // controller must not invent one of its own.
        verify(catalogue).listRecords(eq(0), isNull());
        assertThat(result).bodyJson().extractingPath("$.size").isEqualTo(20);
    }

    @Test
    void responseStatesTheSizeTheServiceUsed() {
        // The "size 1000" scenario of issue #8: the cap is the service's, and the
        // envelope must report the size used, not the size requested.
        when(catalogue.listRecords(0, 1000)).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 66));

        assertThat(mvc.get().uri("/api/records?size=1000"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.size")
                .isEqualTo(100);
    }

    @Test
    void pagePastTheLastOneIsAnEmpty200WithTheTotals() {
        // Issue #8, "Page past the last one": not an error.
        when(catalogue.listRecords(10, 20)).thenReturn(new PageImpl<>(List.of(), PageRequest.of(10, 20), 66));

        MvcTestResult result = mvc.get().uri("/api/records?page=10&size=20").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {"content": [], "page": 10, "size": 20, "totalElements": 66, "totalPages": 4}
                """);
    }

    @Test
    void emptyCatalogueHasZeroPages() {
        when(catalogue.listRecords(0, null)).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        assertThat(mvc.get().uri("/api/records"))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        {"content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0}
                        """);
    }

    @ParameterizedTest(name = "page={0}, size={1} -> detail names {2}")
    @CsvSource({
        // The invalid rows of issue #8.
        "-1, 20, page",
        "abc, 20, page",
        "0, 0, size",
        "0, -5, size",
        "0, abc, size",
        // Edge cases: a number too large for an int is a conversion error, not a
        // huge page, and a decimal size is not rounded.
        "99999999999, 20, page",
        "0, 1.5, size"
    })
    void invalidPageOrSizeIsA400NamingTheParameter(String page, String size, String parameter) {
        MvcTestResult result = mvc.get()
                .uri("/api/records?page={page}&size={size}", page, size)
                .exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$").asMap()
                .containsOnlyKeys("title", "status", "detail", "instance");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(400);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Bad Request");
        assertThat(result).bodyJson().extractingPath("$.instance").isEqualTo("/api/records");
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains(parameter);
        verifyNoInteractions(catalogue);
    }

    @Test
    void negativePageNamesTheParameterAndTheRule() {
        MvcTestResult result = mvc.get().uri("/api/records?page=-1").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        // Not Spring's generic "Validation failure" (Task 15 review, item 3).
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("page must be greater than or equal to 0.");
    }

    @Test
    void sizeBelowOneNamesTheParameterAndTheRule() {
        MvcTestResult result = mvc.get().uri("/api/records?size=0").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("size must be greater than or equal to 1.");
    }

    @Test
    void validationDetailIsEnglishWhateverTheClientLanguage() {
        // Edge case: Hibernate Validator translates its default messages into the
        // request locale ("debe ser mayor que o igual a 1"); every detail must be
        // English (docs/api-conventions.md, section 7).
        MvcTestResult result = mvc.get()
                .uri("/api/records?size=0")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "es-ES")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("size must be greater than or equal to 1.");
    }

    @Test
    void validPageAndSizeArePassedToTheService() {
        when(catalogue.listRecords(anyInt(), eq(5))).thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 66));

        assertThat(mvc.get().uri("/api/records?page=1&size=5")).hasStatusOk();

        verify(catalogue).listRecords(1, 5);
    }

    @Test
    void recordDetailHasEveryField() {
        // Issue #9, "Detail of an existing record".
        Record kindOfBlue = persisted(7, aRecord()
                .withArtist("Miles Davis")
                .withTitle("Kind of Blue")
                .withYear(1959)
                .withLabel("Columbia")
                .withStyle("Jazz")
                .withFormat(Format.LP)
                .withPrice(new BigDecimal("25.00"))
                .withStock(0)
                .build());
        when(catalogue.getRecord(7)).thenReturn(kindOfBlue);

        MvcTestResult result = mvc.get().uri("/api/records/7").exchange();

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        // Strict: exactly these members, and the price a string that keeps its
        // trailing zeros ("25.00", not 25 or "25.0"; plan, bug v2).
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "id": 7, "artist": "Miles Davis", "title": "Kind of Blue", "year": 1959,
                  "label": "Columbia", "style": "Jazz", "format": "LP", "price": "25.00", "stock": 0
                }
                """);
    }

    @Test
    void recordDetailPriceWithoutTwoDecimalsIsWrittenWithTwo() {
        // Edge case: a BigDecimal with scale 1 must still be written with two decimals.
        when(catalogue.getRecord(3)).thenReturn(persisted(3, aRecord().withPrice(new BigDecimal("19.9")).build()));

        assertThat(mvc.get().uri("/api/records/3"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.price")
                .isEqualTo("19.90");
    }

    @Test
    void missingRecordIsA404ProblemDetails() {
        // Issue #9, "Missing record".
        when(catalogue.getRecord(999)).thenThrow(new ResourceNotFoundException("Record", 999L));

        MvcTestResult result = mvc.get().uri("/api/records/999").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Not Found",
                  "status": 404,
                  "detail": "Record 999 was not found.",
                  "instance": "/api/records/999"
                }
                """);
    }

    @ParameterizedTest(name = "id {0} is well formed and goes to the service")
    @ValueSource(longs = {0, -1, Long.MAX_VALUE})
    void anyLongIsAWellFormedId(long id) {
        // Edge cases: 0, a negative id and the largest long are valid 64-bit
        // integers, so they are looked up (and end in a 404 when unknown), never
        // rejected as malformed (docs/api-conventions.md, section 3).
        when(catalogue.getRecord(id)).thenThrow(new ResourceNotFoundException("Record", id));

        assertThat(mvc.get().uri("/api/records/{id}", id)).hasStatus(HttpStatus.NOT_FOUND);

        verify(catalogue).getRecord(id);
    }

    @ParameterizedTest(name = "id ''{0}'' -> 400")
    @ValueSource(strings = {
        // Issue #9, "Malformed record id".
        "abc",
        // Edge cases: a decimal is not truncated, one past Long.MAX_VALUE is a
        // conversion error rather than an overflow, and a number with a suffix
        // is not parsed up to the first bad character.
        "1.5",
        "9223372036854775808",
        "42abc"
    })
    void malformedIdIsA400ProblemDetailsNamingTheId(String id) {
        MvcTestResult result = mvc.get().uri("/api/records/{id}", id).exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$").asMap()
                .containsOnlyKeys("title", "status", "detail", "instance");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(400);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Bad Request");
        assertThat(result).bodyJson().extractingPath("$.instance").isEqualTo("/api/records/" + id);
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("'id'");
        verifyNoInteractions(catalogue);
    }

    /** Gives a built record the id the database would have assigned. */
    private static Record persisted(long id, Record record) {
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }
}
