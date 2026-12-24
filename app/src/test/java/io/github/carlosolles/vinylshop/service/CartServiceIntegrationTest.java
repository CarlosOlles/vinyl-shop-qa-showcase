package io.github.carlosolles.vinylshop.service;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The cart flow with committed transactions: add, change quantity, remove, total;
 * and two simultaneous changes to one cart (Task 22, issue #12).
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
 * constraint, which PostgreSQL only checks at commit.
 *
 * <p><b>Why this layer:</b> commits, lazy loading and row locks only exist with the
 * real transaction manager and engine. {@code CartServiceTest} covers the decisions
 * with mocked repositories. The test is not {@code @Transactional}: that would keep
 * one session open around every call and hide exactly these faults.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The test commits, so it deletes the
 * carts and records it created (cleanup rule in {@code TestDataBuilders}). Same
 * configuration as {@code CatalogueServiceIntegrationTest}, so both share one
 * cached context and one container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CartServiceIntegrationTest {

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
        Record record = records.save(aRecord().withTitle(title).withPrice(price).build());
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

    private boolean aSessionWaitsForALock() {
        return jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_stat_activity"
                        + " WHERE datname = current_database() AND wait_event_type = 'Lock')",
                Boolean.class);
    }

    /** Reads the cart the way the controller does: after the service's transaction has ended. */
    private static void assertCart(Cart cart, String total, Tuple... titlesAndQuantities) {
        assertThat(cart.getLines())
                .extracting(line -> line.getRecord().getTitle(), CartLine::getQuantity)
                .containsExactly(titlesAndQuantities);
        assertThat(cart.getTotal()).hasToString(total);
    }
}
