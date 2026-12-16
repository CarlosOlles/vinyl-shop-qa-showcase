package io.github.carlosolles.vinylshop.controller;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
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
 * responses and the record detail schema.
 *
 * <p><b>Layer:</b> integration (full Spring context with springdoc, MockMvc).
 *
 * <p><b>Risk covered:</b> an endpoint that works but is missing from or wrongly
 * described in {@code /v3/api-docs}, which the OpenAPI baseline (Task 23) and the
 * API tests' response validation (Task 30) read: a parameter typed as a string, a
 * missing default, a price described as a number, members not marked required (a
 * response without them would then pass validation).
 *
 * <p><b>Why this layer:</b> the spec is generated at runtime by springdoc from the
 * annotations, so only a running context shows it. Until Task 23 commits a
 * baseline, this is the only check on it.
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
}
