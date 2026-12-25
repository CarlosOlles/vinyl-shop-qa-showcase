package io.github.carlosolles.vinylshop.apitests;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.github.carlosolles.vinylshop.apitests.support.OpenApiValidation;
import io.github.carlosolles.vinylshop.apitests.support.ProblemDetails;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The life of a cart as a client drives it: find a record, add it, change the
 * quantity, use a discount code, remove the record, and read the cart back after each step.
 *
 * <p><b>Layer:</b> API end-to-end (REST Assured over real HTTP against a running app).
 *
 * <p><b>Risk covered:</b> a cart that is right in one answer and wrong in the next
 * request: a change that is not saved, a total that does not follow the catalogue's
 * price, one customer's change landing in another's cart, more copies than the
 * catalogue says there are (Task 83, issue #132), or a discount that does not follow the
 * cart (Task 86, issue #133). Also an answer that no longer
 * matches the published contract, checked on every request by
 * {@link OpenApiValidation}.
 *
 * <p><b>Why this layer:</b> the cart's rules and rounding are unit tested in
 * {@code CartTest}, and each endpoint in {@code CartControllerTest} with the service
 * mocked. These flows chain real requests, each in its own transaction, through the
 * packaged app.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. Every test creates its own carts, so
 * the tests share no state. The discount codes are those of the seed, which the API cannot
 * change. The API has no endpoint to delete a cart, so they stay behind
 * and nothing can reach them without their random id.
 */
@Tag("regression")
class CartApiTest {

    private static final String CARTS = "/api/carts";
    private static final String ITEMS = CARTS + "/{cart}/items";
    private static final String ITEM = ITEMS + "/{record}";
    private static final String DISCOUNT_CODE = CARTS + "/{cart}/discount-code";

    @Test
    @Tag("smoke")
    void addingARecordToANewCartGivesItsTotal() {
        Item item = search("kind of blue");
        String cart = createCart();

        add(cart, item, 2)
                .body("items.recordId", contains(item.id()))
                .body("total", equalTo(item.times(2)));
    }

    @Test
    void searchAddAndChangeQuantityUpdatesTheTotal() {
        Item paco = search("paco de lucia");
        Item blue = search("kind of blue");
        String cart = createCart();

        add(cart, paco, 1);
        add(cart, blue, 2).body("total", equalTo(sum(paco.times(1), blue.times(2))));

        changeQuantity(cart, paco, 3);

        // Read back in a new request: the change was saved, not only echoed.
        getCart(cart)
                .body("items.recordId", contains(paco.id(), blue.id()))
                .body("items.quantity", contains(3, 2))
                .body("items.lineTotal", contains(paco.times(3), blue.times(2)))
                .body("total", equalTo(sum(paco.times(3), blue.times(2))));
    }

    @Test
    void addingTheSameRecordTwiceThenRemovingItEmptiesTheCart() {
        Item item = search("kind of blue");
        String cart = createCart();

        add(cart, item, 2);
        add(cart, item, 3);
        getCart(cart)
                .body("items", hasSize(1))
                .body("items[0].quantity", equalTo(5))
                .body("total", equalTo(item.times(5)));

        remove(cart, item).statusCode(200);
        getCart(cart)
                .body("items", empty())
                .body("total", equalTo("0.00"));

        // Documented on purpose: the state is the same, but there is nothing left
        // to remove (docs/api-conventions.md, section 8).
        remove(cart, item).spec(ProblemDetails.notFound(CARTS + "/" + cart + "/items/" + item.id()));
    }

    @Test
    void changingOneCartNeverChangesAnother() {
        // The same record in both carts: a change that looks up the item by record
        // only, without the cart, would hit the wrong one.
        Item item = search("kind of blue");
        String mine = createCart();
        String theirs = createCart();
        assertThat(mine).isNotEqualTo(theirs);
        add(mine, item, 1);
        add(theirs, item, 4);

        add(mine, item, 1);
        assertHolds(theirs, item, 4);

        changeQuantity(mine, item, 7);
        assertHolds(theirs, item, 4);
        assertHolds(mine, item, 7);

        remove(mine, item).statusCode(200);
        assertHolds(theirs, item, 4);
        getCart(mine).body("items", empty());
    }

    @ParameterizedTest(name = "{0}")
    // Below the minimum, not converted to 1, and missing.
    @ValueSource(strings = {
        "{\"recordId\":1,\"quantity\":0}",
        "{\"recordId\":1,\"quantity\":1.5}",
        "{\"recordId\":1}"
    })
    void rejectsAnInvalidItemAndLeavesTheCartEmpty(String body) {
        String cart = createCart();

        given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body(body)
        .when()
                .post(ITEMS, cart)
        .then()
                .spec(ProblemDetails.badRequest(CARTS + "/" + cart + "/items"));

        getCart(cart).body("items", empty());
    }

    @Test
    void rejectsACartIdThatIsNotAUuid() {
        given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(CARTS + "/123")
        .then()
                .spec(ProblemDetails.badRequest(CARTS + "/123"));
    }

    @Test
    void answersNotFoundForAnUnknownCart() {
        String unknown = UUID.randomUUID().toString();

        given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(CARTS + "/{cart}", unknown)
        .then()
                .spec(ProblemDetails.notFound(CARTS + "/" + unknown));
    }

    @Test
    void answersNotFoundWhenAddingAnUnknownRecord() {
        String cart = createCart();

        given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body("{\"recordId\":0,\"quantity\":1}")
        .when()
                .post(ITEMS, cart)
        .then()
                .spec(ProblemDetails.notFound(CARTS + "/" + cart + "/items"));
    }

    @Test
    void refusesMoreCopiesThanTheStockAndLeavesTheCartAsItWas() {
        // Edge case: the quantity asked for is exactly the stock, so it is only too many
        // together with the copy that is already in the cart.
        Item item = search("kind of blue");
        String cart = createCart();
        add(cart, item, 1);

        given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body("{\"recordId\":%d,\"quantity\":%d}".formatted(item.id(), item.stock()))
        .when()
                .post(ITEMS, cart)
        .then()
                .spec(ProblemDetails.conflict(CARTS + "/" + cart + "/items"));

        assertHolds(cart, item, 1);
    }

    @Test
    void aDiscountCodeFollowsTheCartUntilItIsRemoved() {
        Item item = search("kind of blue");
        String cart = createCart();
        add(cart, item, 1);

        // Typed as a shopper may type it.
        applyCode(cart, "  vinyl10 ").statusCode(200);
        assertAmounts(cart, "VINYL10", item.times(1), tenPercentOf(item.times(1)));

        // Edge case: a discount that was stored, or taken off twice, is wrong from here on.
        changeQuantity(cart, item, 3);
        assertAmounts(cart, "VINYL10", item.times(3), tenPercentOf(item.times(3)));

        applyCode(cart, "WELCOME5").statusCode(200);
        assertAmounts(cart, "WELCOME5", item.times(3), "5.00");

        removeCode(cart).statusCode(200);
        assertAmounts(cart, null, item.times(3), "0.00");
        // As with an item: there is nothing left to remove.
        removeCode(cart).spec(ProblemDetails.notFound(CARTS + "/" + cart + "/discount-code"));
    }

    @Test
    void refusesAnExpiredDiscountCodeAndKeepsTheOneOfTheCart() {
        Item item = search("kind of blue");
        String cart = createCart();
        add(cart, item, 1);
        applyCode(cart, "WELCOME5").statusCode(200);

        applyCode(cart, "SUMMER10").spec(ProblemDetails.conflict(CARTS + "/" + cart + "/discount-code"));

        assertAmounts(cart, "WELCOME5", item.times(1), "5.00");
    }

    /** A record from the catalogue, with the price and the stock the API publishes for it. */
    private record Item(int id, String price, int stock) {

        String times(int quantity) {
            return new BigDecimal(price).multiply(BigDecimal.valueOf(quantity)).toPlainString();
        }
    }

    /** The first record the search finds, as a customer would pick it. */
    private static Item search(String term) {
        JsonPath page = given()
                .spec(OpenApiValidation.requestSpec())
                .queryParam("q", term)
        .when()
                .get("/api/records")
        .then()
                .statusCode(200)
                .extract().jsonPath();
        List<Map<String, Object>> found = page.getList("content");
        assertThat(found).as("records found for '%s'", term).isNotEmpty();
        Map<String, Object> first = found.getFirst();
        return new Item((int) first.get("id"), (String) first.get("price"), (int) first.get("stock"));
    }

    private static String createCart() {
        JsonPath cart = given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .post(CARTS)
        .then()
                .statusCode(201)
                .body("items", empty())
                .body("total", equalTo("0.00"))
                .extract().jsonPath();
        return cart.getString("id");
    }

    private static ValidatableResponse add(String cart, Item item, int quantity) {
        return given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body("{\"recordId\":%d,\"quantity\":%d}".formatted(item.id(), quantity))
        .when()
                .post(ITEMS, cart)
        .then()
                .statusCode(200);
    }

    private static void changeQuantity(String cart, Item item, int quantity) {
        given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body("{\"quantity\":%d}".formatted(quantity))
        .when()
                .put(ITEM, cart, item.id())
        .then()
                .statusCode(200);
    }

    private static ValidatableResponse remove(String cart, Item item) {
        return given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .delete(ITEM, cart, item.id())
        .then();
    }

    private static ValidatableResponse applyCode(String cart, String code) {
        return given()
                .spec(OpenApiValidation.requestSpec())
                .contentType(ContentType.JSON)
                .body("{\"code\":\"%s\"}".formatted(code))
        .when()
                .post(DISCOUNT_CODE, cart)
        .then();
    }

    private static ValidatableResponse removeCode(String cart) {
        return given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .delete(DISCOUNT_CODE, cart)
        .then();
    }

    /** Reads the cart in a new request; {@code code} is {@code null} for a cart without one. */
    private static void assertAmounts(String cart, String code, String subtotal, String discount) {
        getCart(cart)
                .body("discountCode", equalTo(code))
                .body("discountCodeExpired", equalTo(false))
                .body("subtotal", equalTo(subtotal))
                .body("discount", equalTo(discount))
                .body("total", equalTo(new BigDecimal(subtotal).subtract(new BigDecimal(discount)).toPlainString()));
    }

    private static String tenPercentOf(String subtotal) {
        return new BigDecimal(subtotal).movePointLeft(1).setScale(2, RoundingMode.HALF_EVEN).toPlainString();
    }

    private static ValidatableResponse getCart(String cart) {
        return given()
                .spec(OpenApiValidation.requestSpec())
        .when()
                .get(CARTS + "/{cart}", cart)
        .then()
                .statusCode(200)
                .body("id", equalTo(cart));
    }

    private static void assertHolds(String cart, Item item, int quantity) {
        getCart(cart)
                .body("items.recordId", contains(item.id()))
                .body("items.quantity", contains(quantity))
                .body("total", equalTo(item.times(quantity)));
    }

    private static String sum(String... amounts) {
        BigDecimal sum = BigDecimal.ZERO;
        for (String amount : amounts) {
            sum = sum.add(new BigDecimal(amount));
        }
        return sum.toPlainString();
    }
}
