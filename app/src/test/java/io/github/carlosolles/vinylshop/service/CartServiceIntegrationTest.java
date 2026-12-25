package io.github.carlosolles.vinylshop.service;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.domain.DiscountCodeExpiredException;
import io.github.carlosolles.vinylshop.domain.NotEnoughStockException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import io.github.carlosolles.vinylshop.support.TestDataBuilders.RecordBuilder;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The cart flow with committed transactions: add, change quantity, remove, total;
 * two simultaneous changes to one cart (Task 22, issue #12); the stock limit
 * between requests and between carts (Task 83, issue #132); and the discount code of a
 * cart (Task 86, issue #133).
 *
 * <p><b>Layer:</b> integration (full Spring context, real PostgreSQL in
 * Testcontainers).
 *
 * <p><b>Risk covered:</b> a change that is made in memory but never committed; a
 * cart returned with lines or records that were not loaded, which fails with a
 * {@code LazyInitializationException} as soon as the controller reads it; a failed
 * change that leaves half of itself behind; a change that also reaches the lines of
 * another cart with the same record; and simultaneous requests that lose one
 * of the two changes, or end as a 500 on the deferred one-line-per-record
 * constraint, which PostgreSQL only checks at commit. For the stock: two simultaneous
 * requests that both take the last copy, a refused change that is committed all the
 * same, a cart that cannot be read or lowered once the stock has fallen below it, and
 * a cart that takes copies away from the other carts. For the discount code: one that is
 * not saved, or is lost or applied twice when the cart changes, and a text that PostgreSQL
 * cannot store and ends as a 500.
 *
 * <p><b>Why this layer:</b> commits, lazy loading and row locks only exist with the
 * real transaction manager and engine. {@code CartServiceTest} covers the decisions
 * with mocked repositories, and {@code CartTest} the limits of the stock rule. The test
 * is not {@code @Transactional}: that would keep one session open around every call and
 * hide exactly these faults.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The codes are those of the seed
 * ({@code V5__create_discount_code.sql}), which the test only reads. The test commits, so it deletes the
 * carts and records it created (cleanup rule in {@code TestDataBuilders}). Same
 * configuration as {@code CatalogueServiceIntegrationTest}, so both share one
 * cached context and one container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CartServiceIntegrationTest {

    /** Any moment on which the codes of the seed that have not expired are valid. */
    private static final Instant NOW = Instant.parse("2027-01-15T12:00:00Z");

    @Autowired
    private CartService service;

    @Autowired
    private CartRepository carts;

    @Autowired
    private RecordRepository records;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbc;

    private final List<UUID> createdCarts = new ArrayList<>();
    private final List<Long> createdRecords = new ArrayList<>();

    @AfterEach
    void deleteWhatTheTestCommitted() {
        // Carts first: a record that is in a cart cannot be deleted.
        carts.deleteAllById(createdCarts);
        records.deleteAllById(createdRecords);
    }

    private UUID newCart() {
        UUID id = service.createCart().getId();
        createdCarts.add(id);
        return id;
    }

    private long newRecord(String title, String price) {
        return newRecord(aRecord().withTitle(title).withPrice(price));
    }

    private long newRecord(RecordBuilder builder) {
        Record record = records.save(builder.build());
        createdRecords.add(record.getId());
        return record.getId();
    }

    @Test
    void addChangeQuantityAndRemoveKeepTheCartAndItsTotal() {
        UUID cartId = newCart();
        long first = newRecord("First", "19.99");
        long second = newRecord("Second", "24.50");
        assertCart(service.getCart(cartId), "0.00");

        service.addItem(cartId, first, 1);
        assertCart(service.addItem(cartId, second, 1), "44.49", tuple("First", 1), tuple("Second", 1));

        // The "84.47" scenario of issue #12.
        assertCart(service.changeQuantity(cartId, first, 3), "84.47", tuple("First", 3), tuple("Second", 1));
        // What was returned is also what was committed.
        assertCart(service.getCart(cartId), "84.47", tuple("First", 3), tuple("Second", 1));

        assertCart(service.removeItem(cartId, first), "24.50", tuple("Second", 1));
        assertCart(service.getCart(cartId), "24.50", tuple("Second", 1));

        service.removeItem(cartId, second);
        assertCart(service.getCart(cartId), "0.00");
    }

    @Test
    void addingTheSameRecordInASecondRequestRaisesItsQuantity() {
        UUID cartId = newCart();
        long record = newRecord("Twice", "10.00");

        service.addItem(cartId, record, 1);

        assertCart(service.addItem(cartId, record, 1), "20.00", tuple("Twice", 2));
        assertCart(service.getCart(cartId), "20.00", tuple("Twice", 2));
    }

    @Test
    void changesToOneCartLeaveAnotherCartWithTheSameRecordAsItWas() {
        // Edge case: both carts have a line for the same record, so a statement that
        // finds the line by its record alone would change both. The quantities of the
        // two carts are never the same, so such a change cannot go unnoticed.
        long record = newRecord("Shared", "10.00");
        UUID otherCart = newCart();
        service.addItem(otherCart, record, 2);
        UUID changedCart = newCart();

        service.addItem(changedCart, record, 1);
        assertCart(service.getCart(changedCart), "10.00", tuple("Shared", 1));
        assertCart(service.getCart(otherCart), "20.00", tuple("Shared", 2));

        service.changeQuantity(changedCart, record, 5);
        assertCart(service.getCart(changedCart), "50.00", tuple("Shared", 5));
        assertCart(service.getCart(otherCart), "20.00", tuple("Shared", 2));

        service.removeItem(changedCart, record);
        assertCart(service.getCart(changedCart), "0.00");
        assertCart(service.getCart(otherCart), "20.00", tuple("Shared", 2));
    }

    @Test
    void unknownRecordLeavesTheCartAsItWas() {
        UUID cartId = newCart();
        service.addItem(cartId, newRecord("Kept", "10.00"), 2);

        // Ids start at 1, so -1 is never a record.
        assertThatThrownBy(() -> service.addItem(cartId, -1, 1)).isInstanceOf(ResourceNotFoundException.class);

        assertCart(service.getCart(cartId), "20.00", tuple("Kept", 2));
    }

    @Test
    void simultaneousAddsOfTheSameNewRecordBothCount() throws Exception {
        // Edge case: a double click on "Add to cart". Neither request sees a line
        // for the record unless the second one waits for the first to commit AND
        // reads the lines after waiting; otherwise both insert a line.
        UUID cartId = newCart();
        long record = newRecord("Double Click", "10.00");

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Cart> second = transaction.execute(status -> {
                service.addItem(cartId, record, 1);
                carts.flush();
                Future<Cart> other = executor.submit(() -> service.addItem(cartId, record, 2));
                // Commit the first change only once the second request is waiting
                // for it (or, without a lock, has already finished).
                await().atMost(Duration.ofSeconds(10)).until(() -> other.isDone() || aSessionWaitsForALock());
                return other;
            });

            assertCart(second.get(10, TimeUnit.SECONDS), "30.00", tuple("Double Click", 3));
        }
        assertCart(service.getCart(cartId), "30.00", tuple("Double Click", 3));
    }

    @Test
    void ofTwoSimultaneousAddsOfTheLastCopyOneIsRefused() throws Exception {
        // Edge case: each request fits the stock on its own, but not both. The second
        // one must count the copy that the first one added while it waited. Without the
        // lock both see 2 copies and both are told that they got the third.
        UUID cartId = newCart();
        long record = newRecord(aRecord().withTitle("Last Copy").withPrice("10.00").withStock(3));
        service.addItem(cartId, record, 2);
        assertCart(service.getCart(cartId), "20.00", tuple("Last Copy", 2));

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Cart> second = transaction.execute(status -> {
                service.addItem(cartId, record, 1);
                carts.flush();
                Future<Cart> other = executor.submit(() -> service.addItem(cartId, record, 1));
                // As above: commit only once the second request is waiting or has finished.
                await().atMost(Duration.ofSeconds(10)).until(() -> other.isDone() || aSessionWaitsForALock());
                return other;
            });

            assertThat(second)
                    .failsWithin(Duration.ofSeconds(10))
                    .withThrowableOfType(ExecutionException.class)
                    .withCauseInstanceOf(NotEnoughStockException.class);
        }
        assertCart(service.getCart(cartId), "30.00", tuple("Last Copy", 3));
    }

    @Test
    void aCartAboveAStockThatFellIsReadAsItIsAndCanBeLowered() {
        // Edge case: 4 is lower than what the cart holds and still above the stock.
        UUID cartId = newCart();
        long record = newRecord(aRecord().withTitle("Fewer Left").withPrice("10.00").withStock(5));
        service.addItem(cartId, record, 5);
        // Nothing in the shop changes a stock yet, so the test does it in the database.
        jdbc.update("UPDATE record SET stock = 3 WHERE id = ?", record);

        Cart opened = service.getCart(cartId);
        assertThat(opened.getLines().getFirst().getRecord().getStock()).isEqualTo(3);
        assertCart(opened, "50.00", tuple("Fewer Left", 5));

        service.changeQuantity(cartId, record, 4);
        assertCart(service.getCart(cartId), "40.00", tuple("Fewer Left", 4));
    }

    @Test
    void theLastCopyCanBeInTwoCarts() {
        // A cart does not reserve its copies: the stock is the same after each add.
        long record = newRecord(aRecord().withTitle("Only One").withPrice("10.00").withStock(1));
        UUID theirs = newCart();
        service.addItem(theirs, record, 1);
        assertThat(stockOf(record)).isEqualTo(1);
        UUID mine = newCart();

        service.addItem(mine, record, 1);

        assertCart(service.getCart(mine), "10.00", tuple("Only One", 1));
        assertCart(service.getCart(theirs), "10.00", tuple("Only One", 1));
        assertThat(stockOf(record)).isEqualTo(1);
    }

    @Test
    void aChangeRefusedForStockLeavesTheCommittedCartAsItWas() {
        // Edge case: one copy would still fit, and must not be added either.
        UUID cartId = newCart();
        long record = newRecord(aRecord().withTitle("Three Left").withPrice("10.00").withStock(3));
        service.addItem(cartId, record, 2);

        assertThatThrownBy(() -> service.addItem(cartId, record, 2)).isInstanceOf(NotEnoughStockException.class);
        assertCart(service.getCart(cartId), "20.00", tuple("Three Left", 2));

        assertThatThrownBy(() -> service.changeQuantity(cartId, record, 4))
                .isInstanceOf(NotEnoughStockException.class);
        assertCart(service.getCart(cartId), "20.00", tuple("Three Left", 2));
    }

    @Test
    void theDiscountCodeStaysInTheCartAndFollowsItsSubtotal() {
        UUID cartId = newCart();
        long record = newRecord("Discounted", "20.00");

        // An empty cart can have a code.
        assertDiscount(service.applyDiscountCode(cartId, "VINYL10"), "VINYL10", "0.00", "0.00");
        assertDiscount(service.addItem(cartId, record, 1), "VINYL10", "2.00", "18.00");
        assertDiscount(service.changeQuantity(cartId, record, 2), "VINYL10", "4.00", "36.00");
        // What was returned is also what was committed.
        assertDiscount(service.getCart(cartId), "VINYL10", "4.00", "36.00");

        // Another code replaces it.
        assertDiscount(service.applyDiscountCode(cartId, "WELCOME5"), "WELCOME5", "5.00", "35.00");
        assertDiscount(service.getCart(cartId), "WELCOME5", "5.00", "35.00");

        // The code waits in the empty cart for the next record.
        assertDiscount(service.removeItem(cartId, record), "WELCOME5", "0.00", "0.00");
        assertDiscount(service.addItem(cartId, record, 1), "WELCOME5", "5.00", "15.00");

        service.removeDiscountCode(cartId);
        Cart withoutCode = service.getCart(cartId);
        assertThat(withoutCode.getDiscountCode()).isEmpty();
        assertCart(withoutCode, "20.00", tuple("Discounted", 1));
    }

    @ParameterizedTest(name = "[{index}]")
    // Edge cases: PostgreSQL cannot store a null character, and half of a surrogate pair
    // is not valid UTF-8. Both can be written in JSON.
    @ValueSource(strings = {"NOPE", "\0", "VINYL10\0", "\uD800"})
    void anUnknownDiscountCodeLeavesTheCommittedCartAsItWas(String code) {
        UUID cartId = newCart();
        service.addItem(cartId, newRecord("Kept", "20.00"), 1);
        service.applyDiscountCode(cartId, "VINYL10");

        assertThatThrownBy(() -> service.applyDiscountCode(cartId, code))
                .isInstanceOf(ResourceNotFoundException.class);

        assertDiscount(service.getCart(cartId), "VINYL10", "2.00", "18.00");
    }

    @Test
    void anExpiredDiscountCodeLeavesTheCommittedCartAsItWas() {
        UUID cartId = newCart();
        service.addItem(cartId, newRecord("Kept", "20.00"), 1);
        service.applyDiscountCode(cartId, "VINYL10");

        assertThatThrownBy(() -> service.applyDiscountCode(cartId, "SUMMER10"))
                .isInstanceOf(DiscountCodeExpiredException.class);

        assertDiscount(service.getCart(cartId), "VINYL10", "2.00", "18.00");
    }

    /** The stock in the database, not the one of a record that was loaded before. */
    private int stockOf(long recordId) {
        return jdbc.queryForObject("SELECT stock FROM record WHERE id = ?", Integer.class, recordId);
    }

    private boolean aSessionWaitsForALock() {
        return jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_stat_activity"
                        + " WHERE datname = current_database() AND wait_event_type = 'Lock')",
                Boolean.class);
    }

    /** As {@link #assertCart}: the code must have been loaded with the cart. */
    private static void assertDiscount(Cart cart, String code, String discount, String total) {
        assertThat(cart.getDiscountCode()).map(DiscountCode::getCode).contains(code);
        assertThat(cart.getDiscount(NOW)).hasToString(discount);
        assertThat(cart.getTotal(NOW)).hasToString(total);
    }

    /** Reads the cart the way the controller does: after the service's transaction has ended. */
    private static void assertCart(Cart cart, String total, Tuple... titlesAndQuantities) {
        assertThat(cart.getLines())
                .extracting(line -> line.getRecord().getTitle(), CartLine::getQuantity)
                .containsExactly(titlesAndQuantities);
        assertThat(cart.getTotal(NOW)).hasToString(total);
    }
}
