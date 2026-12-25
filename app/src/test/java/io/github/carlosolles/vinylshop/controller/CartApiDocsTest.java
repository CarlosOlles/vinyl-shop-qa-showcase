package io.github.carlosolles.vinylshop.controller;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * The cart endpoints (Tasks 22 and 86) are documented in the generated OpenAPI spec: each
 * operation with its success and error responses, and the cart and request schemas.
 *
 * <p><b>Layer:</b> integration (full Spring context with springdoc, MockMvc).
 *
 * <p><b>Risk covered:</b> an endpoint missing from or wrongly described in
 * {@code /v3/api-docs}, which the OpenAPI baseline (Task 23) and the API tests'
 * response validation (Task 30) read: a create documented as 200, an amount
 * described as a number, members not marked required (a response without them would
 * then pass validation), an undocumented 400, 404 or 409, a quantity without its minimum,
 * an example of an amount that breaks its own pattern (Task 102).
 *
 * <p><b>Why this layer:</b> springdoc generates the spec at runtime from the
 * annotations, so only a running context shows it.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. Same configuration as
 * {@code RecordApiDocsTest}, so both share one cached context and one container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CartApiDocsTest {

    @Autowired
    private MockMvcTester mvc;

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "post,   /api/carts,                       201, ''",
        "get,    /api/carts/{id},                  200, 400 404",
        "post,   /api/carts/{id}/items,            200, 400 404 409",
        "put,    /api/carts/{id}/items/{recordId}, 200, 400 404 409",
        "delete, /api/carts/{id}/items/{recordId}, 200, 400 404",
        "post,   /api/carts/{id}/discount-code,    200, 400 404 409",
        "delete, /api/carts/{id}/discount-code,    200, 400 404"
    })
    void operationIsDocumentedWithItsResponses(String method, String path, String success, String failures) {
        List<String> errors = failures.isEmpty() ? List.of() : List.of(failures.split(" "));
        List<String> responses = new ArrayList<>(errors);
        responses.add(success);
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String operation = "$.paths['" + path + "']." + method;
                    json.assertThat().extractingPath(operation + ".summary").asString().isNotBlank();
                    json.assertThat()
                            .extractingPath(operation + ".responses['" + success
                                    + "'].content['application/json'].schema['$ref']")
                            .isEqualTo("#/components/schemas/Cart");
                    // Exactly these: no undocumented error, no default 200 left over.
                    json.assertThat().extractingPath(operation + ".responses").asMap()
                            .containsOnlyKeys(responses.toArray(String[]::new));
                    if (!errors.isEmpty()) {
                        for (String error : errors) {
                            json.assertThat()
                                    .extractingPath(operation + ".responses['" + error
                                            + "'].content['application/problem+json'].schema")
                                    .isNotNull();
                        }
                        String id = operation + ".parameters[?(@.name == 'id')].schema";
                        json.assertThat().extractingPath(id + ".format").asArray().containsExactly("uuid");
                    } else {
                        json.assertThat().extractingPath(operation + ".responses['201'].headers.Location").isNotNull();
                    }
                });
    }

    /**
     * All the schemas, not only the cart's: swagger-core reads an example as JSON, so any
     * amount that ends in 0 can lose it ("6.00" was published as "6.0").
     */
    @Test
    void everyExampleOfAnAmountHasTwoDecimals() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.components.schemas.*.properties.*[?(@.pattern)]")
                .asArray()
                // Only amounts have a pattern: the five of the cart, and the price of a record
                // in the list and in its detail.
                .hasSize(7)
                .allSatisfy(amount -> assertThat(((Map<?, ?>) amount).get("example"))
                        .asString()
                        .matches("\\d+\\.\\d{2}"));
    }

    @Test
    void cartAndRequestSchemasAreDocumented() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    String schemas = "$.components.schemas.";
                    json.assertThat().extractingPath(schemas + "Cart.required").asArray()
                            .containsExactlyInAnyOrder(
                                    "id", "items", "subtotal", "discountCode", "discountCodeExpired", "discount",
                                    "total");
                    // A cart without a code would break its own spec otherwise (ADR 0011).
                    json.assertThat().extractingPath(schemas + "Cart.properties.discountCode.nullable")
                            .isEqualTo(true);
                    json.assertThat().extractingPath(schemas + "Cart.properties.id.format").isEqualTo("uuid");
                    json.assertThat().extractingPath(schemas + "CartItem.required").asArray()
                            .containsExactlyInAnyOrder(
                                    "recordId", "artist", "title", "price", "quantity", "lineTotal");
                    for (String amount : new String[] {
                        "Cart.properties.subtotal", "Cart.properties.discount", "Cart.properties.total",
                        "CartItem.properties.price", "CartItem.properties.lineTotal"
                    }) {
                        json.assertThat().extractingPath(schemas + amount + ".type").isEqualTo("string");
                        json.assertThat().extractingPath(schemas + amount + ".pattern").isEqualTo("^\\d+\\.\\d{2}$");
                    }
                    json.assertThat().extractingPath(schemas + "AddCartItem.required").asArray()
                            .containsExactlyInAnyOrder("recordId", "quantity");
                    json.assertThat().extractingPath(schemas + "AddCartItem.properties.recordId.format")
                            .isEqualTo("int64");
                    json.assertThat().extractingPath(schemas + "ChangeCartItemQuantity.required").asArray()
                            .containsExactly("quantity");
                    json.assertThat().extractingPath(schemas + "ApplyDiscountCode.required").asArray()
                            .containsExactly("code");
                    for (String request : new String[] {"AddCartItem", "ChangeCartItemQuantity"}) {
                        json.assertThat().extractingPath(schemas + request + ".properties.quantity.minimum")
                                .isEqualTo(1);
                    }
                });
    }
}
