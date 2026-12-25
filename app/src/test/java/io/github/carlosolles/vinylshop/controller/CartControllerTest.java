package io.github.carlosolles.vinylshop.controller;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.NotEnoughStockException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.service.CartService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * The cart endpoints (Task 22, issue #12): {@code POST /api/carts},
 * {@code GET /api/carts/{id}}, {@code POST /api/carts/{id}/items},
 * {@code PUT} and {@code DELETE /api/carts/{id}/items/{recordId}}. Status codes,
 * the JSON of the cart, the 400s, 404s and 409s (Task 83, issue #132), and
 * {@code Cache-Control} (Task 45).
 *
 * <p><b>Layer:</b> integration slice ({@code @WebMvcTest}: Spring MVC with the real
 * DispatcherServlet, Jackson, Bean Validation and {@code GlobalExceptionHandler};
 * no database).
 *
 * <p><b>Risk covered:</b> a cart serialised in a shape the conventions do not
 * promise (an amount as a number or without two decimals, an empty cart without its
 * list or total); a create without 201 or {@code Location}; a path or body value
 * bound to the wrong argument; a malformed id, a missing field, a quantity below 1
 * or one that is not a JSON integer that reaches the service (where 1.5 would
 * silently become 1) or is not a 400 Problem Details; an unknown cart, record or
 * item that is not a 404 Problem Details; too few copies in stock that is not a 409
 * with its explanation; an answer the browser may store, so that
 * Back shows an old cart (Task 45).
 *
 * <p><b>Why this layer:</b> binding, validation and JSON happen inside Spring MVC; a
 * unit test of the controller methods would skip all three, and a database adds
 * nothing to them.
 *
 * <p><b>Real vs mocked:</b> {@link CartService} is a Mockito bean that returns the
 * cart, or throws the exception, each test gives it. A call with any other argument
 * returns {@code null} and fails the test. The rest of the web layer is real.
 */
@WebMvcTest(CartController.class)
class CartControllerTest {

    private static final UUID CART_ID = UUID.fromString("3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44");
    private static final String CART = "/api/carts/" + CART_ID;

    /** The JSON of {@link #cartWithTwoLines()}: the "84.47" scenario of issue #12. */
    private static final String CART_JSON = """
            {
              "id": "3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44",
              "items": [
                {
                  "recordId": 7, "artist": "Miles Davis", "title": "Kind of Blue",
                  "price": "19.99", "quantity": 3, "lineTotal": "59.97"
                },
                {
                  "recordId": 8, "artist": "Test Artist", "title": "Test Title",
                  "price": "24.50", "quantity": 1, "lineTotal": "24.50"
                }
              ],
              "total": "84.47"
            }
            """;

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CartService carts;

    @Test
    void createCartAnswers201WithItsLocationAndTheEmptyCart() {
        when(carts.createCart()).thenReturn(emptyCart());

        MvcTestResult result = mvc.post().uri("/api/carts").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.CREATED)
                .hasContentType(MediaType.APPLICATION_JSON)
                .hasHeader(HttpHeaders.LOCATION, CART);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {"id": "3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44", "items": [], "total": "0.00"}
                """);
    }

    @Test
    void getCartReturnsItsItemsAndTotal() {
        when(carts.getCart(CART_ID)).thenReturn(cartWithTwoLines());

        MvcTestResult result = mvc.get().uri(CART).exchange();

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        // Strict: exactly these members, so an extra or renamed field fails.
        assertThat(result).bodyJson().isStrictlyEqualTo(CART_JSON);
    }

    @Test
    void addItemReturnsTheWholeCart() {
        when(carts.addItem(CART_ID, 8, 1)).thenReturn(cartWithTwoLines());

        MvcTestResult result = send(HttpMethod.POST, CART + "/items", "{\"recordId\": 8, \"quantity\": 1}");

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo(CART_JSON);
    }

    @Test
    void changeQuantityReturnsTheWholeCart() {
        when(carts.changeQuantity(CART_ID, 7, 3)).thenReturn(cartWithTwoLines());

        MvcTestResult result = send(HttpMethod.PUT, CART + "/items/7", "{\"quantity\": 3}");

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo(CART_JSON);
    }

    @Test
    void removeItemReturnsTheWholeCart() {
        when(carts.removeItem(CART_ID, 9)).thenReturn(cartWithTwoLines());

        MvcTestResult result = mvc.delete().uri(CART + "/items/9").exchange();

        assertThat(result).hasStatusOk().hasContentType(MediaType.APPLICATION_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo(CART_JSON);
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "GET,    /api/carts/123",
        "POST,   /api/carts/123/items",
        "PUT,    /api/carts/123/items/7",
        "DELETE, /api/carts/123/items/7"
    })
    void cartIdThatIsNotAUuidIsA400(String method, String path) {
        MvcTestResult result = send(HttpMethod.valueOf(method), path, "{\"recordId\": 7, \"quantity\": 1}");

        assertProblem(result, HttpStatus.BAD_REQUEST, "'id'");
        verifyNoInteractions(carts);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"PUT", "DELETE"})
    void recordIdThatIsNotAnIntegerIsA400(String method) {
        MvcTestResult result = send(HttpMethod.valueOf(method), CART + "/items/abc", "{\"quantity\": 1}");

        assertProblem(result, HttpStatus.BAD_REQUEST, "'recordId'");
        verifyNoInteractions(carts);
    }

    @ParameterizedTest(name = "quantity {0}")
    @ValueSource(ints = {0, -1})
    void quantityBelowOneIsA400NamingIt(int quantity) {
        // The boundary itself (1) is accepted in addItemReturnsTheWholeCart.
        MvcTestResult add = send(
                HttpMethod.POST, CART + "/items", "{\"recordId\": 7, \"quantity\": %d}".formatted(quantity));
        MvcTestResult change = send(HttpMethod.PUT, CART + "/items/7", "{\"quantity\": %d}".formatted(quantity));

        assertProblem(add, HttpStatus.BAD_REQUEST, "quantity must be greater than or equal to 1.");
        assertProblem(change, HttpStatus.BAD_REQUEST, "quantity must be greater than or equal to 1.");
        verifyNoInteractions(carts);
    }

    @Test
    void missingOrNullBodyFieldIsA400NamingIt() {
        assertProblem(
                send(HttpMethod.POST, CART + "/items", "{\"quantity\": 1}"),
                HttpStatus.BAD_REQUEST,
                "recordId must not be null.");
        assertProblem(
                send(HttpMethod.POST, CART + "/items", "{\"recordId\": 7}"),
                HttpStatus.BAD_REQUEST,
                "quantity must not be null.");
        assertProblem(
                send(HttpMethod.PUT, CART + "/items/7", "{\"quantity\": null}"),
                HttpStatus.BAD_REQUEST,
                "quantity must not be null.");
        verifyNoInteractions(carts);
    }

    @ParameterizedTest(name = "quantity {0}")
    // Edge cases: Jackson can turn each of these into an int (1.5 into 1, "2" into
    // 2, "" into null), which would put a quantity in the cart nobody asked for. The
    // last one does not fit an int.
    @ValueSource(strings = {"1.5", "\"2\"", "\"\"", "\"abc\"", "true", "2147483648"})
    void quantityThatIsNotAJsonIntegerIsA400(String quantity) {
        MvcTestResult add = send(
                HttpMethod.POST, CART + "/items", "{\"recordId\": 7, \"quantity\": %s}".formatted(quantity));
        MvcTestResult change = send(HttpMethod.PUT, CART + "/items/7", "{\"quantity\": %s}".formatted(quantity));

        assertProblem(add, HttpStatus.BAD_REQUEST, "Failed to read request");
        assertProblem(change, HttpStatus.BAD_REQUEST, "Failed to read request");
        verifyNoInteractions(carts);
    }

    @Test
    void unknownCartIsA404OnEveryEndpoint() {
        ResourceNotFoundException notFound = new ResourceNotFoundException("Cart", CART_ID);
        when(carts.getCart(CART_ID)).thenThrow(notFound);
        when(carts.addItem(CART_ID, 7, 1)).thenThrow(notFound);
        when(carts.changeQuantity(CART_ID, 7, 1)).thenThrow(notFound);
        when(carts.removeItem(CART_ID, 7)).thenThrow(notFound);
        String detail = "Cart " + CART_ID + " was not found.";

        assertProblem(mvc.get().uri(CART).exchange(), HttpStatus.NOT_FOUND, detail);
        assertProblem(
                send(HttpMethod.POST, CART + "/items", "{\"recordId\": 7, \"quantity\": 1}"),
                HttpStatus.NOT_FOUND,
                detail);
        assertProblem(
                send(HttpMethod.PUT, CART + "/items/7", "{\"quantity\": 1}"), HttpStatus.NOT_FOUND, detail);
        assertProblem(mvc.delete().uri(CART + "/items/7").exchange(), HttpStatus.NOT_FOUND, detail);
    }

    @Test
    void unknownRecordOrItemIsA404() {
        when(carts.addItem(CART_ID, 999, 1)).thenThrow(new ResourceNotFoundException("Record", 999));
        when(carts.changeQuantity(CART_ID, 999, 1)).thenThrow(new ResourceNotFoundException("Cart item", 999));
        when(carts.removeItem(CART_ID, 999)).thenThrow(new ResourceNotFoundException("Cart item", 999));

        assertProblem(
                send(HttpMethod.POST, CART + "/items", "{\"recordId\": 999, \"quantity\": 1}"),
                HttpStatus.NOT_FOUND,
                "Record 999 was not found.");
        assertProblem(
                send(HttpMethod.PUT, CART + "/items/999", "{\"quantity\": 1}"),
                HttpStatus.NOT_FOUND,
                "Cart item 999 was not found.");
        assertProblem(
                mvc.delete().uri(CART + "/items/999").exchange(),
                HttpStatus.NOT_FOUND,
                "Cart item 999 was not found.");
    }

    @ParameterizedTest(name = "{0} {1}")
    // The largest quantity that can be read: a maximum in the validation would answer 400
    // before the stock is checked. One more is a 400, in the test above.
    @CsvSource(delimiter = '|', value = {
        "POST | /items   | {\"recordId\": 7, \"quantity\": 2147483647}",
        "PUT  | /items/7 | {\"quantity\": 2147483647}"
    })
    void quantityTheServiceRefusesIsA409(String method, String path, String body) {
        NotEnoughStockException refused = new NotEnoughStockException(
                aRecord().withTitle("Kind of Blue").withStock(3).build());
        when(carts.addItem(CART_ID, 7, Integer.MAX_VALUE)).thenThrow(refused);
        when(carts.changeQuantity(CART_ID, 7, Integer.MAX_VALUE)).thenThrow(refused);

        MvcTestResult result = send(HttpMethod.valueOf(method), CART + path, body);

        assertThat(result).hasStatus(HttpStatus.CONFLICT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        // Strict: the number of copies is only in the text (ADR 0011).
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                {
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Only 3 copies of \\"Kind of Blue\\" are in stock.",
                  "instance": "%s"
                }
                """.formatted(CART + path));
    }

    @ParameterizedTest(name = "{0} {1} {2} is a {3}")
    // Edge cases: an unknown path (404), 405 and 415 are decided before a controller
    // method is chosen, so a header set by the controller would be missing there.
    @CsvSource(delimiter = '|', value = {
        "POST   | /api/carts              | application/json | 201",
        "GET    | /api/carts/{id}         | application/json | 200",
        "POST   | /api/carts/{id}/items   | application/json | 200",
        "PUT    | /api/carts/{id}/items/7 | application/json | 200",
        "DELETE | /api/carts/{id}/items/7 | application/json | 200",
        "GET    | /api/carts/123          | application/json | 400",
        "GET    | /api/carts/{unknown}    | application/json | 404",
        "GET    | /api/carts/{id}/nothing | application/json | 404",
        "GET    | /api/carts              | application/json | 405",
        "PUT    | /api/carts/{id}/items/8 | application/json | 409",
        "POST   | /api/carts/{id}/items   | text/plain       | 415",
        "GET    | /api/carts/{broken}     | application/json | 500"
    })
    void everyResponseTellsTheBrowserNotToStoreIt(String method, String path, String contentType, int status) {
        UUID unknown = UUID.fromString("00000000-0000-4000-8000-000000000404");
        UUID broken = UUID.fromString("00000000-0000-4000-8000-000000000500");
        when(carts.createCart()).thenReturn(emptyCart());
        when(carts.getCart(CART_ID)).thenReturn(cartWithTwoLines());
        when(carts.addItem(CART_ID, 7, 1)).thenReturn(cartWithTwoLines());
        when(carts.changeQuantity(CART_ID, 7, 1)).thenReturn(cartWithTwoLines());
        when(carts.removeItem(CART_ID, 7)).thenReturn(cartWithTwoLines());
        when(carts.changeQuantity(CART_ID, 8, 1))
                .thenThrow(new NotEnoughStockException(aRecord().withStock(0).build()));
        when(carts.getCart(unknown)).thenThrow(new ResourceNotFoundException("Cart", unknown));
        when(carts.getCart(broken)).thenThrow(new IllegalStateException("database is down"));
        String uri = path.replace("{id}", CART_ID.toString())
                .replace("{unknown}", unknown.toString())
                .replace("{broken}", broken.toString());

        MvcTestResult result = mvc.method(HttpMethod.valueOf(method))
                .uri(uri)
                .contentType(MediaType.parseMediaType(contentType))
                .content("PUT".equals(method) ? "{\"quantity\": 1}" : "{\"recordId\": 7, \"quantity\": 1}")
                .exchange();

        assertThat(result).hasStatus(status).hasHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    private MvcTestResult send(HttpMethod method, String path, String body) {
        return mvc.method(method)
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    private static void assertProblem(MvcTestResult result, HttpStatus status, String detail) {
        assertThat(result).hasStatus(status).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(status.value());
        assertThat(result).bodyJson().extractingPath("$.detail").asString().contains(detail);
    }

    /** A cart as the service returns it: saved, so it has its id. */
    private static Cart emptyCart() {
        Cart cart = new Cart();
        ReflectionTestUtils.setField(cart, "id", CART_ID);
        return cart;
    }

    private static Cart cartWithTwoLines() {
        Cart cart = emptyCart();
        cart.add(persistedRecord(7, aRecord()
                .withArtist("Miles Davis")
                .withTitle("Kind of Blue")
                .withPrice("19.99")
                .build()), 3);
        cart.add(persistedRecord(8, aRecord().withPrice("24.50").build()), 1);
        return cart;
    }

    private static Record persistedRecord(long id, Record record) {
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }
}
