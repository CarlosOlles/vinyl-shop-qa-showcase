package io.github.carlosolles.vinylshop.controller;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.InvalidRequestException;
import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.domain.RecordSort;
import io.github.carlosolles.vinylshop.service.CatalogueFacets;
import io.github.carlosolles.vinylshop.service.CatalogueService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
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
 * record, the validation of {@code page} and {@code size}, and the filters
 * ({@code yearFrom}, {@code yearTo}, {@code label}, {@code style}, {@code format};
 * issue #10) and the order ({@code sort}, issue #131). {@code GET /api/records/facets}: the JSON of the facets.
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
 * Problem Details naming the parameter (the invalid rows of issue #8); the
 * smallest valid {@code size}, 1, rejected with them; defaults
 * that are not applied when the parameters are left out; a filter not bound or
 * bound to the wrong field, an empty form value turned into a filter or a 400, an
 * unknown format or a non-integer year that reaches the service or is not a 400
 * naming the parameter, {@code yearFrom > yearTo} answered with anything but a 400
 * Problem Details; an order that is not bound, an empty one that is not the default, or
 * an unknown one that is not a 400 naming the value; facets with a missing member, a null list or the path read as a
 * record id; a record detail missing a field or with a numeric price, an unknown id
 * answered with anything but a 404 Problem Details, and a malformed id
 * ({@code abc}, {@code 1.5}, past {@code Long.MAX_VALUE}) that reaches the service
 * or is not a 400; the cart's {@code Cache-Control: no-store} (Task 45) reaching the
 * catalogue, which the browser may keep.
 *
 * <p><b>Why this layer:</b> parameter binding, validation and JSON serialisation
 * happen inside Spring MVC; a unit test of the controller method would skip all
 * three, and a database adds nothing to them.
 *
 * <p><b>Real vs mocked:</b> {@link CatalogueService} is a Mockito bean, so each
 * test decides the page, facets or record the service returns (or the 400 or 404 it
 * throws) and can check what the controller asked it for. Everything else in the
 * web layer is real.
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
        when(catalogue.listRecords(RecordFilter.NONE, null, 1, 2))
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
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(record, whole), PageRequest.of(0, 20), 2));

        MvcTestResult result = mvc.get().uri("/api/records").exchange();

        assertThat(result).bodyJson().extractingPath("$.content[0].price").isEqualTo("19.90");
        assertThat(result).bodyJson().extractingPath("$.content[1].price").isEqualTo("20.00");
    }

    @Test
    void withoutParametersAsksForPage0AndTheDefaultSize() {
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        MvcTestResult result = mvc.get().uri("/api/records").exchange();

        assertThat(result).hasStatusOk();
        // The default size is the service's to apply (null = not given), so the
        // controller must not invent one of its own.
        verify(catalogue).listRecords(eq(RecordFilter.NONE), isNull(), eq(0), isNull());
        assertThat(result).bodyJson().extractingPath("$.size").isEqualTo(20);
    }

    @Test
    void responseStatesTheSizeTheServiceUsed() {
        // The "size 1000" scenario of issue #8: the cap is the service's, and the
        // envelope must report the size used, not the size requested.
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, 1000))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 100), 66));

        assertThat(mvc.get().uri("/api/records?size=1000"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.size")
                .isEqualTo(100);
    }

    @Test
    void pagePastTheLastOneIsAnEmpty200WithTheTotals() {
        // Issue #8, "Page past the last one": not an error.
        when(catalogue.listRecords(RecordFilter.NONE, null, 10, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(10, 20), 66));

        MvcTestResult result = mvc.get().uri("/api/records?page=10&size=20").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {"content": [], "page": 10, "size": 20, "totalElements": 66, "totalPages": 4}
                """);
    }

    @Test
    void emptyCatalogueHasZeroPages() {
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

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
        when(catalogue.listRecords(eq(RecordFilter.NONE), isNull(), anyInt(), eq(5)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 66));

        assertThat(mvc.get().uri("/api/records?page=1&size=5")).hasStatusOk();

        verify(catalogue).listRecords(RecordFilter.NONE, null, 1, 5);
    }

    @Test
    void sizeOfOneIsAcceptedAndPassedToTheService() {
        // Edge case: the lower limit of size. The rejected side of the limit, 0, is
        // in invalidPageOrSizeIsA400NamingTheParameter.
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, 1))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 1), 66));

        assertThat(mvc.get().uri("/api/records?size=1")).hasStatusOk();

        verify(catalogue).listRecords(RecordFilter.NONE, null, 0, 1);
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

    @Test
    void searchEveryFilterAndThePaginationReachTheService() {
        // Issue #10, "Filters are combined with AND" and "Filters work with
        // pagination", and issue #11, "Search combined with filters and pagination":
        // the search term, all five filters and both page parameters in one request.
        RecordFilter filter = new RecordFilter("miles davis", 1970, 1980, "Blue Note", "Jazz", Format.LP);
        when(catalogue.listRecords(filter, null, 2, 5)).thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 5), 3));

        MvcTestResult result = mvc.get()
                .uri("/api/records?q={q}&yearFrom=1970&yearTo=1980&label={label}"
                                + "&style=Jazz&format=LP&page=2&size=5",
                        " miles   davis ",
                        "Blue Note")
                .exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {"content": [], "page": 2, "size": 5, "totalElements": 3, "totalPages": 1}
                """);
        verify(catalogue).listRecords(filter, null, 2, 5);
    }

    @Test
    void emptyFilterValuesMeanNoFilter() {
        // Edge case: an HTML form sends every field, empty for "any"
        // (q=&label=&format=...). That is no search and no filter, not a 400 and
        // not a search or filter on "" (D9).
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 66));

        assertThat(mvc.get().uri("/api/records?q=&yearFrom=&yearTo=&label=&style=&format=")).hasStatusOk();

        verify(catalogue).listRecords(RecordFilter.NONE, null, 0, null);
    }

    @ParameterizedTest(name = "{0}={1} -> 400 naming {0}")
    @CsvSource({
        // Issue #10, "Unknown format".
        "format, 8-track",
        // Edge cases: formats are upper case as listed (the facets return them that
        // way), and a format is one value, not a list.
        "format, lp",
        "format, 'LP,EP'",
        // Years are integers.
        "yearFrom, abc",
        "yearTo, 1975.5",
        "yearFrom, 99999999999"
    })
    void invalidFilterValueIsA400NamingTheParameter(String parameter, String value) {
        MvcTestResult result = mvc.get().uri("/api/records?{parameter}={value}", parameter, value).exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$").asMap()
                .containsOnlyKeys("title", "status", "detail", "instance");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(400);
        assertThat(result).bodyJson().extractingPath("$.instance").isEqualTo("/api/records");
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("'" + parameter + "'");
        verifyNoInteractions(catalogue);
    }

    @ParameterizedTest
    @EnumSource(RecordSort.class)
    void orderReachesTheServiceWithTheSearchTheFiltersAndThePage(RecordSort sort) {
        // Issue #131, "Choose an order" and "Order combined with search, filters and pages".
        RecordFilter filter = new RecordFilter("miles davis", 1970, 1980, "Blue Note", "Jazz", Format.LP);
        when(catalogue.listRecords(filter, sort, 2, 5))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 5), 3));

        assertThat(mvc.get().uri(
                "/api/records?q=miles davis&yearFrom=1970&yearTo=1980&label=Blue Note&style=Jazz&format=LP"
                        + "&sort={sort}&page=2&size=5",
                sort.name())).hasStatusOk();

        verify(catalogue).listRecords(filter, sort, 2, 5);
    }

    @Test
    void emptyOrderIsTheDefaultOne() {
        // Issue #131, "An empty order": like an empty filter, what a form sends when
        // nothing is chosen.
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 66));

        assertThat(mvc.get().uri("/api/records?sort=")).hasStatusOk();

        verify(catalogue).listRecords(RecordFilter.NONE, null, 0, null);
    }

    @ParameterizedTest(name = "sort={0} -> 400")
    // Edge cases: a known order in lower case, one without its direction, and a field
    // that has no order.
    @ValueSource(strings = {"lowest_price", "PRICE", "TITLE_ASC"})
    void unknownOrderIsA400NamingTheValue(String sort) {
        MvcTestResult result = mvc.get().uri("/api/records?sort={sort}", sort).exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Failed to convert 'sort' with value: '%s'",
                  "instance": "/api/records"
                }
                """.formatted(sort));
        verifyNoInteractions(catalogue);
    }

    @Test
    void yearsInTheWrongOrderAreA400ProblemDetails() {
        // Issue #10, "Year range in the wrong order". The rule is the service's; this
        // checks the web layer turns its exception into the common error format.
        RecordFilter filter = new RecordFilter(null, 1990, 1980, null, null, null);
        when(catalogue.listRecords(filter, null, 0, null))
                .thenThrow(new InvalidRequestException("yearFrom (1990) must not be greater than yearTo (1980)."));

        MvcTestResult result = mvc.get().uri("/api/records?yearFrom=1990&yearTo=1980").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "yearFrom (1990) must not be greater than yearTo (1980).",
                  "instance": "/api/records"
                }
                """);
    }

    @Test
    void facetsAreSerialisedWithEveryMember() {
        // Issue #10, "Filter options come from the catalogue". Also proves that
        // "facets" is routed to its own endpoint, not read as a malformed record id.
        when(catalogue.facets()).thenReturn(new CatalogueFacets(
                List.of("Blue Note", "Columbia"), List.of("Jazz", "Rock"), List.of(Format.EP, Format.LP), 1954, 2018));

        MvcTestResult result = mvc.get().uri("/api/records/facets").exchange();

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        // Strict: exactly these members, in the service's order; formats as strings.
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "labels": ["Blue Note", "Columbia"],
                  "styles": ["Jazz", "Rock"],
                  "formats": ["EP", "LP"],
                  "minYear": 1954,
                  "maxYear": 2018
                }
                """);
        verify(catalogue, never()).getRecord(anyLong());
    }

    @Test
    void facetsOfAnEmptyCatalogueKeepEveryMember() {
        // Edge case: no records means empty lists and null years, never missing
        // members (docs/api-conventions.md, section 2).
        when(catalogue.facets()).thenReturn(new CatalogueFacets(List.of(), List.of(), List.of(), null, null));

        assertThat(mvc.get().uri("/api/records/facets"))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        {"labels": [], "styles": [], "formats": [], "minYear": null, "maxYear": null}
                        """);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/api/records", "/api/records/7", "/api/records/facets"})
    void catalogueResponsesHaveNoCacheControl(String path) {
        when(catalogue.listRecords(RecordFilter.NONE, null, 0, null))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        when(catalogue.getRecord(7)).thenReturn(persisted(7, aRecord().build()));
        when(catalogue.facets()).thenReturn(new CatalogueFacets(List.of(), List.of(), List.of(), null, null));

        // Only the cart rule may add the header: see CartControllerTest.
        assertThat(mvc.get().uri(path)).hasStatusOk().doesNotContainHeader(HttpHeaders.CACHE_CONTROL);
    }

    /** Gives a built record the id the database would have assigned. */
    private static Record persisted(long id, Record record) {
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }
}
