package io.github.carlosolles.vinylshop.apitests;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import io.github.carlosolles.vinylshop.apitests.support.OpenApiValidation;
import io.github.carlosolles.vinylshop.apitests.support.ProblemDetails;
import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The catalogue as a client uses it: list, walk the pages of a search, open a record.
 *
 * <p><b>Layer:</b> API end-to-end (REST Assured over real HTTP against a running app).
 *
 * <p><b>Risk covered:</b> parts that work alone but not together. Search, filters,
 * order and pagination end in one query plus a count, so a wrong combination loses,
 * repeats or misplaces records on some page. A search term with an accent that the server decodes
 * with the wrong charset, so it finds nothing. Also an answer that no longer matches the
 * published contract, checked on every request by {@link OpenApiValidation}.
 *
 * <p><b>Why this layer:</b> the variants of each rule (accents, wildcards, year
 * bounds, each order, page sizes) are covered in {@code :app} by {@code RecordSearchTest},
 * {@code RecordFilterTest}, {@code RecordSortTest} and {@code RecordControllerTest}. Only here do query
 * string, controller, SQL and JSON of the packaged app run in one request.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The tests only read the seeded
 * catalogue, and take ids and expected results from the API, not from the seed file.
 */
@Tag("regression")
class CatalogueApiTest {

    private static final String RECORDS = "/api/records";
    /** The largest page the API gives (docs/api-conventions.md, section 5). */
    private static final int MAX_PAGE_SIZE = 100;

    @Test
    @Tag("smoke")
    void listsTheFirstPageOfTheCatalogue() {
        JsonPath page = given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(RECORDS)
        .then()
                .statusCode(200)
                .body("page", equalTo(0))
                .body("size", equalTo(20))
                .extract().jsonPath();

        // An empty catalogue is a valid answer for the spec, but not a working shop.
        assertThat(page.getList("content")).isNotEmpty();
    }

    @Test
    @Tag("smoke")
    void showsTheDetailOfARecordFromTheList() {
        Map<String, Object> listed = wholeCatalogue().getFirst();

        Map<String, Object> detail = given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(RECORDS + "/{id}", listed.get("id"))
        .then()
                .statusCode(200)
                .extract().jsonPath().getMap("");

        assertThat(detail).containsAllEntriesOf(listed);
    }

    @Test
    void walkingThePagesOfAFilteredSearchFindsEveryMatchOnce() {
        // Each condition excludes records the other two let through, so ignoring
        // any of them on the pages or in the totals changes the result.
        List<Object> matches = idsOf(record -> contains(record, "the")
                && "Jazz".equals(record.get("style"))
                && year(record) >= 1958 && year(record) <= 1965);

        assertThat(walk(Map.of("q", "the", "style", "Jazz", "yearFrom", 1958, "yearTo", 1965), 3, matches.size()))
                .containsExactlyElementsOf(matches);
    }

    @Test
    void walkingThePagesOfAFilterFindsEveryMatchOnce() {
        List<Object> matches = idsOf(record -> "Rock".equals(record.get("style")) && "LP".equals(record.get("format")));

        assertThat(walk(Map.of("style", "Rock", "format", "LP"), 5, matches.size()))
                .containsExactlyElementsOf(matches);
    }

    @Test
    void walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder() {
        List<Map<String, Object>> matches = wholeCatalogue().stream()
                .filter(record -> "Rock".equals(record.get("style")) && "LP".equals(record.get("format")))
                .sorted(Comparator.comparing(CatalogueApiTest::price).reversed()
                        .thenComparing(CatalogueApiTest::id))
                .toList();
        // Edge case: records with the same price go by id, ascending although the price is
        // descending. Without two of them, a tie-breaker in the wrong direction would pass.
        // A missing one can still pass here, because PostgreSQL may return ties by id by
        // chance: RecordSortTest in :app catches that.
        assertThat(matches.stream().map(CatalogueApiTest::price).distinct().count())
                .as("different prices: fewer than the matches, so at least two share one")
                .isLessThan(matches.size());

        assertThat(walk(Map.of("style", "Rock", "format", "LP", "sort", "PRICE_DESC"), 5, matches.size()))
                .containsExactlyElementsOf(matches.stream().map(record -> record.get("id")).toList());
    }

    @Test
    void searchWithAnAccentInTheAddressFindsTheSameRecordsAsWithoutIt() {
        // REST Assured sends the Ó as its UTF-8 bytes, %C3%93, like a browser. Only here
        // does Tomcat decode them: the slices of :app use MockMvc or call the repository.
        List<Object> withoutAccent = search("camaron");

        // Two empty lists would be equal too.
        assertThat(withoutAccent).isNotEmpty();
        assertThat(search("CAMARÓN")).containsExactlyElementsOf(withoutAccent);
    }

    @ParameterizedTest(name = "?{0}={1}")
    @CsvSource({"page, -1", "size, 0", "format, 8-track", "yearFrom, abc"})
    void rejectsAnInvalidParameter(String parameter, String value) {
        given()
                .spec(OpenApiValidation.requestSpec())
                .queryParam(parameter, value)
        .when()
                .get(RECORDS)
        .then()
                .spec(ProblemDetails.badRequest(RECORDS));
    }

    @Test
    void rejectsAYearRangeThatEndsBeforeItStarts() {
        // Each year is valid alone: this 400 comes from the domain rule, not from
        // Spring's parameter conversion like the ones above.
        given()
                .spec(OpenApiValidation.requestSpec())
                .queryParam("yearFrom", 1990)
                .queryParam("yearTo", 1980)
        .when()
                .get(RECORDS)
        .then()
                .spec(ProblemDetails.badRequest(RECORDS));
    }

    @Test
    void rejectsARecordIdThatIsNotANumber() {
        given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(RECORDS + "/abc")
        .then()
                .spec(ProblemDetails.badRequest(RECORDS + "/abc"));
    }

    @ParameterizedTest
    // 0 is never assigned; the other is the largest valid id.
    @ValueSource(longs = {0, Long.MAX_VALUE})
    void answersNotFoundForAnUnknownRecord(long id) {
        given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(RECORDS + "/{id}", id)
        .then()
                .spec(ProblemDetails.notFound(RECORDS + "/" + id));
    }

    /** The ids on the first page of a search. */
    private static List<Object> search(String term) {
        return given()
                .spec(OpenApiValidation.requestSpec())
                .queryParam("q", term)
        .when()
                .get(RECORDS)
        .then()
                .statusCode(200)
                .extract().jsonPath().getList("content.id");
    }

    /**
     * The ids on every page, in the order received. Checks on each page that the
     * totals describe the whole result, and that the page after the last is empty.
     */
    private static List<Object> walk(Map<String, ?> query, int size, int expectedTotal) {
        int expectedPages = Math.ceilDiv(expectedTotal, size);
        assertThat(expectedPages).as("the walk needs several pages to prove anything").isGreaterThan(1);

        List<Object> ids = new ArrayList<>();
        for (int page = 0; page < expectedPages; page++) {
            ids.addAll(page(query, page, size, expectedTotal, expectedPages).getList("content.id"));
        }
        assertThat(page(query, expectedPages, size, expectedTotal, expectedPages).getList("content"))
                .as("the page after the last one")
                .isEmpty();
        return ids;
    }

    private static JsonPath page(Map<String, ?> query, int page, int size, int expectedTotal, int expectedPages) {
        return given()
                .spec(OpenApiValidation.requestSpec())
                .queryParams(query)
                .queryParam("page", page)
                .queryParam("size", size)
        .when()
                .get(RECORDS)
        .then()
                .statusCode(200)
                .body("page", equalTo(page))
                .body("size", equalTo(size))
                .body("totalElements", equalTo(expectedTotal))
                .body("totalPages", equalTo(expectedPages))
                .extract().jsonPath();
    }

    /** Every record, in one unfiltered page: the reference the walks are compared with. */
    private static List<Map<String, Object>> wholeCatalogue() {
        JsonPath page = given()
                .spec(OpenApiValidation.requestSpec())
                .queryParam("size", MAX_PAGE_SIZE)
        .when()
                .get(RECORDS)
        .then()
                .statusCode(200)
                .extract().jsonPath();
        List<Map<String, Object>> records = page.getList("content");
        assertThat(records).as("the catalogue fits in one page").hasSize(page.getInt("totalElements"));
        return records;
    }

    private static List<Object> idsOf(Predicate<Map<String, Object>> condition) {
        return wholeCatalogue().stream().filter(condition).map(record -> record.get("id")).toList();
    }

    private static boolean contains(Map<String, Object> record, String text) {
        return (record.get("artist") + "\n" + record.get("title")).toLowerCase(Locale.ROOT).contains(text);
    }

    /** The price as a number: the API sends it as text, and as text 9.90 is more than 100.00. */
    private static BigDecimal price(Map<String, Object> record) {
        return new BigDecimal((String) record.get("price"));
    }

    private static long id(Map<String, Object> record) {
        return ((Number) record.get("id")).longValue();
    }

    private static int year(Map<String, Object> record) {
        return (int) record.get("year");
    }
}
