package io.github.carlosolles.vinylshop.repository;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Mapping of {@link Cart} and {@link CartLine} and the constraints of the
 * {@code cart} and {@code cart_line} tables (Task 21, issue #12).
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}: JPA, Flyway and the
 * repositories only, no web layer), on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> a cart id that is guessable or not generated, lines that
 * are lost, duplicated or reordered on the way to the database, a removed line that
 * stays in the table, a cart whose lines outlive it, and a database that accepts a
 * line the domain forbids (quantity below 1, a second line for the same record, a
 * record or cart that does not exist); and reading a cart (Task 22) with one query
 * per line, out of order, or not at all when it is empty; and a discount code (Task 85,
 * issue #133) that is not saved with its cart, or not loaded with it.
 *
 * <p><b>Why this layer:</b> id generation, cascades, orphan removal, Hibernate's
 * flush order and the check, unique and foreign-key constraints only exist with
 * JPA and the real engine; the domain rules themselves are unit-tested in
 * {@code CartTest}.
 *
 * <p><b>Real vs mocked:</b> everything is real: Flyway applies V1 to V5 on the
 * PostgreSQL container ({@link PostgresTestcontainer}), nothing is mocked. Each
 * test runs in a transaction that is rolled back; carts reference records the test
 * saves itself, never seed rows (cleanup rule in {@code TestDataBuilders}).
 */
@DataJpaTest
// Keep the container's datasource instead of looking for an embedded one (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class CartRepositoryTest {

    /** Before the last day of {@link #savedCode}. */
    private static final Instant NOW = Instant.parse("2027-01-15T12:00:00Z");

    @Autowired
    private CartRepository repository;

    @Autowired
    private RecordRepository records;

    @Autowired
    private DiscountCodeRepository codes;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    private Record savedRecord(String title, String price) {
        return records.saveAndFlush(aRecord().withTitle(title).withPrice(price).build());
    }

    private DiscountCode savedCode(String code) {
        return codes.saveAndFlush(DiscountCode.ofAmount(code, new BigDecimal("5.00"), LocalDate.of(2027, 1, 31)));
    }

    /** Writes pending changes and forgets every loaded entity, so the next read hits the database. */
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private int lineRows(UUID cartId) {
        return jdbc.queryForObject("SELECT count(*) FROM cart_line WHERE cart_id = ?", Integer.class, cartId);
    }

    @Test
    void savedCartGetsARandomVersion4Uuid() {
        Cart first = repository.saveAndFlush(new Cart());
        Cart second = repository.saveAndFlush(new Cart());

        // Version 4 is the random one; 1, 6 and 7 embed a timestamp and would make
        // the next cart's id easier to guess.
        assertThat(first.getId()).isNotNull();
        assertThat(first.getId().version()).isEqualTo(4);
        assertThat(second.getId()).isNotEqualTo(first.getId());
    }

    @Test
    void cartWithLinesIsReadBackInTheOrderRecordsWereAdded() {
        Record later = savedRecord("Added First", "19.90");
        Record earlier = savedRecord("Added Second", "5.05");
        Cart cart = new Cart();
        // Edge case: the record with the higher id goes in first, so ordering by
        // record id would fail where ordering by line id passes.
        cart.add(later, 3);
        cart.add(earlier, 2);
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();

        Cart found = repository.findById(id).orElseThrow();

        assertThat(found.getLines())
                .extracting(line -> line.getRecord().getTitle(), CartLine::getQuantity)
                .containsExactly(
                        tuple("Added First", 3),
                        tuple("Added Second", 2));
        assertThat(found.getTotal(NOW).toString()).isEqualTo("69.80");
    }

    @Test
    void findWithLinesLoadsTheCartItsLinesAndTheirRecordsInOneQuery() {
        Cart cart = new Cart();
        // Added in reverse id order: the fetch must keep the order records were added.
        Record earlier = savedRecord("Lower Id", "10.00");
        cart.add(savedRecord("Higher Id", "19.90"), 1);
        cart.add(earlier, 2);
        cart.applyDiscountCode(savedCode("TESTONEQUERY"));
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();
        Statistics statistics = entityManager.getEntityManager()
                .getEntityManagerFactory()
                .unwrap(SessionFactory.class)
                .getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        Cart found = repository.findWithLinesById(id).orElseThrow();

        assertThat(found.getLines())
                .extracting(line -> line.getRecord().getTitle())
                .containsExactly("Higher Id", "Lower Id");
        assertThat(found.getTotal(NOW)).hasToString("34.90");
        assertThat(found.getDiscountCode()).map(DiscountCode::getCode).contains("TESTONEQUERY");
        // One, not one per line: reading the lines, the total and the code loads nothing more.
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void cartWithoutLinesIsFoundByBothReads() {
        // Edge case: an inner join on the lines would lose an empty cart.
        UUID id = repository.saveAndFlush(new Cart()).getId();
        flushAndClear();

        assertThat(repository.findWithLinesById(id)).get().extracting(Cart::getLines).asList().isEmpty();
        entityManager.clear();
        assertThat(repository.findForUpdate(id)).get().extracting(Cart::getLines).asList().isEmpty();
    }

    @Test
    void readingACartForAChangeAlsoLoadsItsCode() {
        // Edge cases: the cart has no lines, and its row is read first without the code, to
        // lock it. The second query must still load the code: it is read after the
        // transaction, when it is too late to load it.
        Cart cart = new Cart();
        cart.applyDiscountCode(savedCode("TESTLOCKED"));
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();

        Cart found = repository.findForUpdate(id).orElseThrow();

        assertThat(Hibernate.isInitialized(found.getDiscountCode().orElseThrow())).isTrue();
    }

    @Test
    void replacingTheCodeOfACartIsSaved() {
        Cart cart = new Cart();
        cart.applyDiscountCode(savedCode("TESTFIRST"));
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();

        repository.findForUpdate(id).orElseThrow().applyDiscountCode(savedCode("TESTSECOND"));
        flushAndClear();

        assertThat(repository.findWithLinesById(id).orElseThrow().getDiscountCode())
                .map(DiscountCode::getCode)
                .contains("TESTSECOND");
    }

    @Test
    void unknownCartIsNotFoundByEitherRead() {
        UUID unknown = UUID.randomUUID();

        assertThat(repository.findWithLinesById(unknown)).isEmpty();
        assertThat(repository.findForUpdate(unknown)).isEmpty();
    }

    @Test
    void addingARecordAgainAfterReloadingUpdatesTheExistingRow() {
        Record record = savedRecord("Twice", "10.00");
        Cart cart = new Cart();
        cart.add(record, 1);
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();

        // A fresh persistence context: the record is a different Java object now.
        Cart reloaded = repository.findById(id).orElseThrow();
        reloaded.add(records.findById(record.getId()).orElseThrow(), 2);
        flushAndClear();

        assertThat(lineRows(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT quantity FROM cart_line WHERE cart_id = ?", Integer.class, id))
                .isEqualTo(3);
    }

    @Test
    void removedLineIsDeletedFromTheDatabase() {
        Record kept = savedRecord("Kept", "10.00");
        Record removed = savedRecord("Removed", "10.00");
        Cart cart = new Cart();
        cart.add(kept, 1);
        cart.add(removed, 1);
        UUID id = repository.saveAndFlush(cart).getId();

        cart.remove(removed.getId());
        flushAndClear();

        assertThat(lineRows(id)).isEqualTo(1);
        assertThat(repository.findById(id).orElseThrow().getLines())
                .extracting(line -> line.getRecord().getTitle())
                .containsExactly("Kept");
    }

    @Test
    void removingAndAddingTheSameRecordAgainInOneTransactionFlushes() {
        Record record = savedRecord("Back Again", "10.00");
        Cart cart = new Cart();
        cart.add(record, 1);
        UUID id = repository.saveAndFlush(cart).getId();

        // Edge case: Hibernate flushes inserts before deletes, so the new line
        // reaches the database while the old one is still there. The one-line-per-
        // record constraint is deferred to commit for exactly this case.
        cart.remove(record.getId());
        cart.add(record, 4);
        flushAndClear();
        jdbc.execute("SET CONSTRAINTS ALL IMMEDIATE");

        assertThat(lineRows(id)).isEqualTo(1);
        assertThat(repository.findById(id).orElseThrow().getLines())
                .singleElement()
                .extracting(CartLine::getQuantity)
                .isEqualTo(4);
    }

    @Test
    void deletingACartDeletesItsLines() {
        Cart cart = new Cart();
        cart.add(savedRecord("Gone With The Cart", "10.00"), 1);
        UUID id = repository.saveAndFlush(cart).getId();

        repository.delete(cart);
        flushAndClear();

        assertThat(repository.findById(id)).isEmpty();
        assertThat(lineRows(id)).isZero();
    }

    @Test
    void deletingACartWithSqlDeletesItsLinesToo() {
        Cart cart = new Cart();
        cart.add(savedRecord("Cascaded", "10.00"), 1);
        UUID id = repository.saveAndFlush(cart).getId();
        flushAndClear();

        // A cleanup job for abandoned carts (or someone in a SQL client) will
        // delete carts without going through JPA; ON DELETE CASCADE covers that.
        jdbc.update("DELETE FROM cart WHERE id = ?", id);

        assertThat(lineRows(id)).isZero();
    }

    @Test
    void cartInsertedWithSqlAlsoGetsARandomUuid() {
        UUID id = jdbc.queryForObject("INSERT INTO cart DEFAULT VALUES RETURNING id", UUID.class);

        assertThat(id.version()).isEqualTo(4);
    }

    @Test
    void databaseRejectsQuantityBelowOne() {
        UUID cartId = repository.saveAndFlush(new Cart()).getId();
        Record record = savedRecord("Zero", "10.00");

        // The entity cannot produce quantity 0, so only SQL can reach this case.
        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO cart_line (cart_id, record_id, quantity) VALUES (?, ?, 0)",
                        cartId,
                        record.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("cart_line_quantity_positive");
    }

    @Test
    void databaseRejectsASecondLineForTheSameRecord() {
        UUID cartId = repository.saveAndFlush(new Cart()).getId();
        Record record = savedRecord("Duplicate", "10.00");
        String insert = "INSERT INTO cart_line (cart_id, record_id, quantity) VALUES (?, ?, 1)";
        jdbc.update(insert, cartId, record.getId());

        // The constraint is deferred to commit and the test transaction never
        // commits, so force the check now.
        assertThatThrownBy(() -> {
                    jdbc.update(insert, cartId, record.getId());
                    jdbc.execute("SET CONSTRAINTS ALL IMMEDIATE");
                })
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("cart_line_one_per_record");
    }

    @Test
    void databaseRejectsALineForARecordThatDoesNotExist() {
        UUID cartId = repository.saveAndFlush(new Cart()).getId();

        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO cart_line (cart_id, record_id, quantity) VALUES (?, -1, 1)", cartId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("cart_line_record_fk");
    }

    @Test
    void databaseRejectsALineForACartThatDoesNotExist() {
        Record record = savedRecord("No Cart", "10.00");

        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO cart_line (cart_id, record_id, quantity) VALUES (?, ?, 1)",
                        UUID.randomUUID(),
                        record.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("cart_line_cart_fk");
    }
}
