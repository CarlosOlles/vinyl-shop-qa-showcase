package io.github.carlosolles.vinylshop.controller;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * {@code GET /api/records} is documented in the generated OpenAPI spec: summary,
 * both parameters with their defaults and bounds, the 200 and 400 responses, and
 * the record and envelope schemas with every member required; and
 * {@code GET /api/records/{id}} with its 64-bit path id, the 200, 400 and 404
 * responses and the record detail schema; the catalogue filters with
 * their types and the allowed formats, and {@code GET /api/records/facets} with
 * its schema (Task 19); the search term {@code q} (Task 20); the orders of
 * {@code sort} (Task 81); and the
 * {@code instance} of the error schema every endpoint shares (Task 46).
 *
 * <p><b>Layer:</b> integration (full Spring context with springdoc, MockMvc).
 *
 * <p><b>Risk covered:</b> an endpoint that works but is missing from or wrongly
 * described in {@code /v3/api-docs}, which the OpenAPI baseline (Task 23) and the
 * API tests' response validation (Task 30) read: a parameter typed as a string, a
 * missing default, a price described as a number, members not marked required (a
 * response without them would then pass validation), a filter missing or typed
 * loosely (the search term {@code q} included), a format list that drifts from
 * the enum, an order missing from the values of {@code sort}, a facets year that is not marked nullable, an error {@code instance}
 * whose format rejects the path the API answers.
 *
 * <p><b>Why this layer:</b> the spec is generated at runtime by springdoc from the
 * annotations, so only a running context shows it. The baseline
 * check ({@code openApiCheck}, Task 23) reports that something changed; these
 * assertions say what must never be wrong, even in an updated baseline.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. Same configuration as
 * {@code ApplicationIntegrationTest}, so it reuses that cached context and its
 * PostgreSQL container instead of starting another one.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class RecordApiDocsTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void catalogueEndpointIsDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String get = "$.paths['/api/records'].get";
                    json.assertThat().extractingPath(get + ".summary").asString().isNotBlank();

                    String page = get + ".parameters[?(@.name == 'page')]";
                    json.assertThat().extractingPath(page + ".in").asArray().containsExactly("query");
                    json.assertThat().extractingPath(page + ".schema.type").asArray().containsExactly("integer");
                    json.assertThat().extractingPath(page + ".schema.minimum").asArray().containsExactly(0);
                    json.assertThat().extractingPath(page + ".schema.default").asArray().containsExactly(0);

                    String size = get + ".parameters[?(@.name == 'size')]";
                    json.assertThat().extractingPath(size + ".schema.type").asArray().containsExactly("integer");
                    json.assertThat().extractingPath(size + ".schema.minimum").asArray().containsExactly(1);
                    json.assertThat().extractingPath(size + ".schema.default").asArray().containsExactly(20);
                    json.assertThat().extractingPath(size + ".description").asArray()
                            .singleElement()
                            .asString()
                            .contains("capped to 100");

                    json.assertThat().extractingPath(get + ".responses['200'].content['application/json'].schema")
                            .isNotNull();
                    json.assertThat()
                            .extractingPath(get + ".responses['400'].content['application/problem+json'].schema")
                            .isNotNull();

                    json.assertThat().extractingPath("$.components.schemas.Record.properties.price.type")
                            .isEqualTo("string");
                    json.assertThat().extractingPath("$.components.schemas.Record.properties.price.pattern")
                            .isEqualTo("^\\d+\\.\\d{2}$");
                    json.assertThat().extractingPath("$.components.schemas.Record.required").asArray()
                            .containsExactlyInAnyOrder(
                                    "id", "artist", "title", "year", "label", "style", "format", "price", "stock");
                    json.assertThat().extractingPath("$.components.schemas.PageResponseRecord.required").asArray()
                            .containsExactlyInAnyOrder("content", "page", "size", "totalElements", "totalPages");
                });
    }

    @Test
    void catalogueFiltersAreDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String get = "$.paths['/api/records'].get";
                    for (String year : new String[] {"yearFrom", "yearTo"}) {
                        String parameter = get + ".parameters[?(@.name == '" + year + "')]";
                        json.assertThat().extractingPath(parameter + ".in").asArray().containsExactly("query");
                        json.assertThat().extractingPath(parameter + ".required").asArray().containsExactly(false);
                        json.assertThat().extractingPath(parameter + ".schema.type").asArray()
                                .containsExactly("integer");
                    }
                    for (String text : new String[] {"q", "label", "style"}) {
                        String parameter = get + ".parameters[?(@.name == '" + text + "')]";
                        json.assertThat().extractingPath(parameter + ".required").asArray().containsExactly(false);
                        json.assertThat().extractingPath(parameter + ".schema.type").asArray()
                                .containsExactly("string");
                    }
                    // The allowed formats are listed, so a client (and the API tests'
                    // validation, Task 30) knows any other value is a 400.
                    String format = get + ".parameters[?(@.name == 'format')]";
                    json.assertThat().extractingPath(format + ".required").asArray().containsExactly(false);
                    json.assertThat().extractingPath(format + ".schema.enum").asArray()
                            .singleElement()
                            .asInstanceOf(InstanceOfAssertFactories.LIST)
                            .containsExactly("LP", "EP", "SINGLE");
                    json.assertThat().extractingPath(get + ".responses['400'].description").asString()
                            .contains("yearFrom is greater than yearTo");
                });
    }

    @Test
    void ordersAreDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String get = "$.paths['/api/records'].get";
                    String sort = get + ".parameters[?(@.name == 'sort')]";
                    json.assertThat().extractingPath(sort + ".in").asArray().containsExactly("query");
                    json.assertThat().extractingPath(sort + ".required").asArray().containsExactly(false);
                    // The names are the contract with the clients (ADR 0011).
                    json.assertThat().extractingPath(sort + ".schema.enum").asArray()
                            .singleElement()
                            .asInstanceOf(InstanceOfAssertFactories.LIST)
                            .containsExactly("LOWEST_PRICE", "PRICE_DESC", "YEAR_ASC", "YEAR_DESC", "NEWEST");
                    json.assertThat().extractingPath(get + ".responses['400'].description").asString()
                            .contains("sort is not one of the orders");
                });
    }

    @Test
    void facetsEndpointIsDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String get = "$.paths['/api/records/facets'].get";
                    json.assertThat().extractingPath(get + ".summary").asString().isNotBlank();
                    json.assertThat().doesNotHavePath(get + ".parameters");
                    json.assertThat()
                            .extractingPath(get + ".responses['200'].content['application/json'].schema['$ref']")
                            .isEqualTo("#/components/schemas/Facets");

                    String facets = "$.components.schemas.Facets";
                    json.assertThat().extractingPath(facets + ".required").asArray()
                            .containsExactlyInAnyOrder("labels", "styles", "formats", "minYear", "maxYear");
                    json.assertThat().extractingPath(facets + ".properties.labels.type").isEqualTo("array");
                    json.assertThat().extractingPath(facets + ".properties.labels.items.type").isEqualTo("string");
                    json.assertThat().extractingPath(facets + ".properties.styles.items.type").isEqualTo("string");
                    json.assertThat().extractingPath(facets + ".properties.formats.items.enum").asArray()
                            .containsExactly("LP", "EP", "SINGLE");
                    // Always present, and null only for an empty catalogue
                    // (docs/api-conventions.md, section 2). OpenAPI 3.0 notation: 3.1
                    // would be a type list, which openapi-diff cannot read (Task 23).
                    for (String year : new String[] {"minYear", "maxYear"}) {
                        String property = facets + ".properties." + year;
                        json.assertThat().extractingPath(property + ".type").isEqualTo("integer");
                        json.assertThat().extractingPath(property + ".nullable").isEqualTo(true);
                    }
                });
    }

    @Test
    void recordDetailEndpointIsDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String get = "$.paths['/api/records/{id}'].get";
                    json.assertThat().extractingPath(get + ".summary").asString().isNotBlank();

                    String id = get + ".parameters[?(@.name == 'id')]";
                    json.assertThat().extractingPath(id + ".in").asArray().containsExactly("path");
                    json.assertThat().extractingPath(id + ".required").asArray().containsExactly(true);
                    // A 64-bit id: an int32 here would make generated clients and the
                    // API tests' validation reject ids above 2^31-1.
                    json.assertThat().extractingPath(id + ".schema.type").asArray().containsExactly("integer");
                    json.assertThat().extractingPath(id + ".schema.format").asArray().containsExactly("int64");

                    json.assertThat()
                            .extractingPath(get + ".responses['200'].content['application/json'].schema['$ref']")
                            .isEqualTo("#/components/schemas/RecordDetail");
                    json.assertThat()
                            .extractingPath(get + ".responses['400'].content['application/problem+json'].schema")
                            .isNotNull();
                    json.assertThat()
                            .extractingPath(get + ".responses['404'].content['application/problem+json'].schema")
                            .isNotNull();

                    String detail = "$.components.schemas.RecordDetail";
                    json.assertThat().extractingPath(detail + ".properties.price.type").isEqualTo("string");
                    json.assertThat().extractingPath(detail + ".properties.price.pattern")
                            .isEqualTo("^\\d+\\.\\d{2}$");
                    json.assertThat().extractingPath(detail + ".properties.id.format").isEqualTo("int64");
                    json.assertThat().extractingPath(detail + ".required").asArray()
                            .containsExactlyInAnyOrder(
                                    "id", "artist", "title", "year", "label", "style", "format", "price", "stock");
                });
    }

    /**
     * Edge case: swagger-core reads an example that looks like a number as one and
     * drops its trailing zero, so {@code "19.90"} was published as {@code "19.9"},
     * which the schema's own pattern rejects.
     */
    @Test
    void priceExamplesFollowTheDocumentedPattern() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    for (String schema : new String[] {"Record", "RecordDetail"}) {
                        json.assertThat()
                                .extractingPath("$.components.schemas." + schema + ".properties.price.example")
                                .asString()
                                .matches("^\\d+\\.\\d{2}$");
                    }
                });
    }

    /**
     * Edge case: springdoc publishes a {@code java.net.URI} as {@code format: uri},
     * an absolute URI, but {@code instance} is the request path, so every error
     * response failed validation against the spec (found by Task 30). A path is a
     * {@code uri-reference}, the format RFC 9457 gives this member.
     */
    @Test
    void errorInstanceIsDocumentedAsAUriReference() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.components.schemas.ProblemDetail.properties.instance.format")
                .isEqualTo("uri-reference");
    }
}
