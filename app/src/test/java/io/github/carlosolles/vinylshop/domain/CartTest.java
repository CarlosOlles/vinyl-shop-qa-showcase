package io.github.carlosolles.vinylshop.domain;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Business rules of the anonymous cart (Task 21, issue #12): one line per record,
 * quantity of at least 1, no more copies than the stock (Task 83, issue #132), the total
 * as {@code BigDecimal} rounded HALF_EVEN to two decimals, and the discount code (Task 85,
 * issue #133).
 *
 * <p><b>Layer:</b> unit (plain JUnit, no Spring context, no database).
 *
 * <p><b>Risk covered:</b> a second line for a record already in the cart, a line
 * with quantity 0 or less (from adding, changing or overflowing the quantity), more
 * copies than the shop has, a cart that cannot be lowered because it already has too
 * many (the stock can fall while a cart waits), a refusal that changes the cart, a
 * total computed in floating point or rounded with another rule (HALF_UP is the
 * usual slip), changes that touch the wrong line, and a discount that is applied twice,
 * goes on after the code has expired, or makes the total negative.
 *
 * <p><b>Why this layer:</b> the rules are pure arithmetic and list handling inside
 * {@link Cart}; a unit test proves each one in milliseconds and is what PIT mutates
 * (Task 33). The database constraints that back them up are tested separately in
 * {@code CartRepositoryTest}.
 *
 * <p><b>Real vs mocked:</b> real {@link Cart} and {@link Record} objects, nothing
 * mocked. Records are not persisted, so each test gives them the id the database
 * would have assigned ({@link #persistedRecord}).
 */
class CartTest {

    /** Any moment: only a discount code makes the total depend on it. */
    private static final Instant NOW = Instant.parse("2027-01-15T12:00:00Z");

    /**
     * A record as the cart sees it once it is in the catalogue: the cart matches
     * lines by record id, which only the database assigns, so the test sets it.
     */
    private static Record persistedRecord(long id, String price) {
        Record record = aRecord().withPrice(price).build();
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }

    /** A record with this title and stock. The title is part of the refusal's message. */
    private static Record kindOfBlue(int stock) {
        Record record = aRecord()
                .withTitle("Kind of Blue")
                .withPrice("19.99")
                .withStock(stock)
                .build();
        ReflectionTestUtils.setField(record, "id", 1L);
        return record;
    }

    /**
     * A cart that got its copies while there were enough, and then the stock fell. The
     * shop never changes a stock, so the test sets the field.
     */
    private static Cart cartAboveTheStock(int held, int stock) {
        Record record = kindOfBlue(held);
        Cart cart = new Cart();
        cart.add(record, held);
        ReflectionTestUtils.setField(record, "stock", stock);
        return cart;
    }

    // Keep at least one test outside the @Nested classes: SonarCloud analyses without the
    // JUnit library, does not look inside them, and reports a class without tests (java:S2187).
    @Test
    void newCartIsEmptyWithZeroTotal() {
        Cart cart = new Cart();

        assertThat(cart.getLines()).isEmpty();
        // toString: an empty cart still shows money with two decimals, "0.00".
        assertThat(cart.getTotal(NOW).toString()).isEqualTo("0.00");
    }

    @Nested
    class Adding {

        @Test
        void addingARecordCreatesALineWithThatQuantity() {
            Cart cart = new Cart();
            Record record = persistedRecord(1, "19.90");

            cart.add(record, 2);

            assertThat(cart.getLines()).singleElement().satisfies(line -> {
                assertThat(line.getRecord()).isSameAs(record);
                assertThat(line.getQuantity()).isEqualTo(2);
            });
        }

        @Test
        void addingARecordAlreadyInTheCartIncrementsItsQuantityInsteadOfAddingALine() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "19.90"), 2);

            cart.add(persistedRecord(1, "19.90"), 3);

            // A different Java object for the same record (as after reloading it)
            // must still hit the existing line: lines are matched by record id.
            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(5);
        }

        @Test
        void differentRecordsGetOneLineEachInTheOrderTheyWereAdded() {
            Cart cart = new Cart();

            cart.add(persistedRecord(2, "10.00"), 1);
            cart.add(persistedRecord(1, "20.00"), 1);

            assertThat(cart.getLines()).extracting(line -> line.getRecord().getId()).containsExactly(2L, 1L);
        }

        @ParameterizedTest(name = "quantity {0} is rejected")
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void addingLessThanOneIsRejectedAndLeavesTheCartUnchanged(int quantity) {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "19.90"), 2);

            // Edge case: a negative add to an existing line would otherwise be a
            // back door to lowering, or zeroing, its quantity.
            assertThatThrownBy(() -> cart.add(persistedRecord(1, "19.90"), quantity))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("at least 1");
            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(2);
        }

        @Test
        void incrementBeyondTheLargestQuantityFailsInsteadOfWrappingAround() {
            Cart cart = new Cart();
            cart.add(kindOfBlue(Integer.MAX_VALUE), Integer.MAX_VALUE);

            // Edge case: plain int addition would wrap to a negative quantity, which is
            // below any stock.
            assertThatThrownBy(() -> cart.add(kindOfBlue(Integer.MAX_VALUE), 1))
                    .isInstanceOf(NotEnoughStockException.class);
            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(Integer.MAX_VALUE);
        }

        @Test
        void aRecordWithoutIdCannotBeAdded() {
            Cart cart = new Cart();

            // Two unsaved records would both have a null id and be merged into one
            // line; the database would reject the line anyway (foreign key).
            assertThatThrownBy(() -> cart.add(aRecord().build(), 1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("persisted");
        }
    }

    @Nested
    class ChangingAndRemoving {

        @Test
        void changingTheQuantitySetsItOnThatLineOnly() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 1);
            cart.add(persistedRecord(2, "10.00"), 1);

            boolean changed = cart.changeQuantity(2L, 4);

            assertThat(changed).isTrue();
            assertThat(cart.getLines()).extracting(CartLine::getQuantity).containsExactly(1, 4);
        }

        @Test
        void changingTheQuantityToOneIsAllowed() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 3);

            // Lower bound is inclusive.
            cart.changeQuantity(1L, 1);

            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(1);
        }

        @ParameterizedTest(name = "quantity {0} is rejected")
        @ValueSource(ints = {0, -1})
        void changingTheQuantityBelowOneIsRejectedAndLeavesTheLineUnchanged(int quantity) {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 3);

            // Removing a line is its own operation; quantity 0 is not a way to do it.
            assertThatThrownBy(() -> cart.changeQuantity(1L, quantity))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("at least 1");
            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(3);
        }

        @Test
        void changingTheQuantityOfARecordNotInTheCartChangesNothing() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 3);

            boolean changed = cart.changeQuantity(99L, 5);

            assertThat(changed).isFalse();
            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(3);
        }

        @Test
        void removingARecordRemovesItsLineOnly() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 1);
            cart.add(persistedRecord(2, "10.00"), 1);

            boolean removed = cart.remove(1L);

            assertThat(removed).isTrue();
            assertThat(cart.getLines()).extracting(line -> line.getRecord().getId()).containsExactly(2L);
        }

        @Test
        void removingARecordNotInTheCartChangesNothing() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 1);

            boolean removed = cart.remove(99L);

            assertThat(removed).isFalse();
            assertThat(cart.getLines()).hasSize(1);
        }

        @Test
        void linesCannotBeChangedFromOutsideTheCart() {
            Cart cart = new Cart();

            // Otherwise a caller could add a line with no quantity check at all.
            assertThatThrownBy(() -> cart.getLines().clear()).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    /** Story #132 and docs/api-conventions.md, section 10. */
    @Nested
    class StockLimit {

        @ParameterizedTest(name = "stock {0}, {1} in the cart, {2} more")
        @CsvSource({"3, 0, 3", "3, 2, 1", "1, 0, 1"})
        void addingUpToExactlyTheStockIsAccepted(int stock, int held, int added) {
            Cart cart = cartHolding(stock, held);

            cart.add(kindOfBlue(stock), added);

            assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(stock);
        }

        @ParameterizedTest(name = "stock {0}, {1} in the cart, {2} more")
        // Each text of the message with its limit: 2 is the first plural. The last one
        // does not fit an int together with the copy in the cart.
        @CsvSource(delimiter = '|', value = {
            "3 | 2 | 2          | Only 3 copies of \"Kind of Blue\" are in stock.",
            "3 | 0 | 4          | Only 3 copies of \"Kind of Blue\" are in stock.",
            "2 | 0 | 3          | Only 2 copies of \"Kind of Blue\" are in stock.",
            "1 | 1 | 1          | Only 1 copy of \"Kind of Blue\" is in stock.",
            "0 | 0 | 1          | \"Kind of Blue\" is sold out.",
            "3 | 1 | 2147483647 | Only 3 copies of \"Kind of Blue\" are in stock."
        })
        void addingMoreThanTheStockIsRefusedAndLeavesTheCartUnchanged(
                int stock, int held, int added, String message) {
            Cart cart = cartHolding(stock, held);

            assertThatThrownBy(() -> cart.add(kindOfBlue(stock), added))
                    .isInstanceOf(NotEnoughStockException.class)
                    .hasMessage(message);
            assertHolds(cart, held);
        }

        @Test
        void copiesOfOtherRecordsDoNotCount() {
            // Edge case: 3 copies are in the cart, but none of them is of the record added.
            Cart cart = cartHolding(3, 3);
            Record lastCopy = aRecord().withStock(1).build();
            ReflectionTestUtils.setField(lastCopy, "id", 2L);

            cart.add(lastCopy, 1);

            assertThat(cart.getLines()).extracting(CartLine::getQuantity).containsExactly(3, 1);
        }

        @Test
        void changingToExactlyTheStockIsAccepted() {
            Cart cart = cartHolding(3, 1);

            cart.changeQuantity(1L, 3);

            assertHolds(cart, 3);
            assertThat(cart.getTotal(NOW)).hasToString("59.97");
        }

        @ParameterizedTest(name = "to {0}")
        @ValueSource(ints = {4, Integer.MAX_VALUE})
        void changingToMoreThanTheStockIsRefusedAndLeavesTheCartUnchanged(int quantity) {
            Cart cart = cartHolding(3, 1);

            assertThatThrownBy(() -> cart.changeQuantity(1L, quantity))
                    .isInstanceOf(NotEnoughStockException.class)
                    .hasMessage("Only 3 copies of \"Kind of Blue\" are in stock.");
            assertHolds(cart, 1);
        }

        @ParameterizedTest(name = "stock {0}, from 5 to {1}")
        // Still above the stock, exactly the stock, the same 5 copies (which changes
        // nothing), and a record that has sold out in the meantime.
        @CsvSource({"3, 4", "3, 3", "3, 5", "0, 1"})
        void aCartAboveTheStockCanBeLoweredOrKept(int stock, int quantity) {
            Cart cart = cartAboveTheStock(5, stock);

            cart.changeQuantity(1L, quantity);

            assertHolds(cart, quantity);
        }

        @Test
        void aCartAboveTheStockCannotBeRaised() {
            Cart cart = cartAboveTheStock(5, 3);

            assertThatThrownBy(() -> cart.changeQuantity(1L, 6)).isInstanceOf(NotEnoughStockException.class);
            assertThatThrownBy(() -> cart.add(kindOfBlue(3), 1)).isInstanceOf(NotEnoughStockException.class);
            assertHolds(cart, 5);
        }

        @Test
        void aCartAboveTheStockCanBeEmptied() {
            Cart cart = cartAboveTheStock(5, 3);

            cart.remove(1L);

            assertHolds(cart, 0);
        }

        /** A cart with {@code held} copies of a record with this stock; no line for 0. */
        private static Cart cartHolding(int stock, int held) {
            Cart cart = new Cart();
            if (held > 0) {
                cart.add(kindOfBlue(stock), held);
            }
            return cart;
        }

        private static void assertHolds(Cart cart, int quantity) {
            if (quantity == 0) {
                assertThat(cart.getLines()).isEmpty();
            } else {
                assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(quantity);
            }
        }
    }

    @Nested
    class Total {

        @Test
        void totalIsTheSumOfPriceTimesQuantity() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "19.90"), 3);
            cart.add(persistedRecord(2, "5.05"), 2);

            // 59.70 + 10.10; a double would give 69.80000000000001.
            assertThat(cart.getTotal(NOW).toString()).isEqualTo("69.80");
        }

        @Test
        void totalFollowsQuantityChangesAndRemovals() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "10.00"), 1);
            cart.add(persistedRecord(2, "2.50"), 1);

            cart.changeQuantity(1L, 3);
            cart.remove(2L);

            assertThat(cart.getTotal(NOW).toString()).isEqualTo("30.00");
        }

        @Test
        void totalIsRoundedHalfEvenDownWhenTheDigitBeforeIsEven() {
            Cart cart = new Cart();
            // Edge case: prices in the catalogue have two decimals, so rounding
            // only shows with a price that has more (e.g. a future discount).
            // 0.125 -> 0.12 with HALF_EVEN; HALF_UP would give 0.13.
            cart.add(persistedRecord(1, "0.125"), 1);

            assertThat(cart.getTotal(NOW).toString()).isEqualTo("0.12");
        }

        @Test
        void totalIsRoundedHalfEvenUpWhenTheDigitBeforeIsOdd() {
            Cart cart = new Cart();
            // 0.135 -> 0.14: HALF_EVEN, not plain truncation (DOWN would give 0.13).
            cart.add(persistedRecord(1, "0.135"), 1);

            assertThat(cart.getTotal(NOW).toString()).isEqualTo("0.14");
        }

        @Test
        void totalIsRoundedOnceAfterSummingNotPerLine() {
            Cart cart = new Cart();
            // Edge case: 0.005 + 0.005 = 0.010 -> 0.01. Rounding each line first
            // (HALF_EVEN: 0.00 + 0.00) would lose a cent.
            cart.add(persistedRecord(1, "0.005"), 1);
            cart.add(persistedRecord(2, "0.005"), 1);

            assertThat(cart.getTotal(NOW).toString()).isEqualTo("0.01");
        }

        @Test
        void totalKeepsTwoDecimalsForWholePrices() {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, "20"), 2);

            assertThat(cart.getTotal(NOW).toString()).isEqualTo("40.00");
        }
    }

    /**
     * Story #133 and docs/api-conventions.md, section 10. Rounding and the exact end of
     * the last day are in {@code DiscountCodeTest}.
     */
    @Nested
    class Discount {

        private static final LocalDate LAST_DAY = LocalDate.of(2027, 1, 31);
        private static final Instant BEFORE_THE_LAST_DAY = noon(LAST_DAY.minusDays(1));

        private static Instant noon(LocalDate day) {
            return Clock.fixed(day.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC).instant();
        }

        private static Cart cartWorth(String price) {
            Cart cart = new Cart();
            cart.add(persistedRecord(1, price), 1);
            return cart;
        }

        private static DiscountCode tenPercent() {
            return DiscountCode.ofPercentage("VINYL10", 10, LAST_DAY);
        }

        private static DiscountCode fiveOff() {
            return DiscountCode.ofAmount("WELCOME5", new BigDecimal("5.00"), LAST_DAY);
        }

        private static void assertAmounts(Cart cart, Instant now, String subtotal, String discount, String total) {
            assertThat(cart.getSubtotal()).hasToString(subtotal);
            assertThat(cart.getDiscount(now)).hasToString(discount);
            assertThat(cart.getTotal(now)).hasToString(total);
        }

        @Test
        void aCartWithoutACodeHasNoDiscount() {
            Cart cart = cartWorth("20.00");

            assertThat(cart.getDiscountCode()).isEmpty();
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "20.00", "0.00", "20.00");
        }

        @Test
        void theDiscountIsTakenOffTheSubtotal() {
            Cart cart = cartWorth("20.00");

            cart.applyDiscountCode(tenPercent());

            assertThat(cart.getDiscountCode()).map(DiscountCode::getCode).contains("VINYL10");
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "20.00", "2.00", "18.00");
        }

        @Test
        void changingAQuantityDoesNotApplyTheDiscountTwice() {
            Cart cart = cartWorth("20.00");
            cart.applyDiscountCode(tenPercent());
            // Read first: a stored discount would be from this subtotal.
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "20.00", "2.00", "18.00");

            cart.changeQuantity(1L, 2);

            assertAmounts(cart, BEFORE_THE_LAST_DAY, "40.00", "4.00", "36.00");
            // Reading again gives the same amounts.
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "40.00", "4.00", "36.00");
        }

        @Test
        void anotherCodeReplacesTheFirstOne() {
            Cart cart = cartWorth("20.00");
            cart.applyDiscountCode(tenPercent());

            cart.applyDiscountCode(fiveOff());

            assertThat(cart.getDiscountCode()).map(DiscountCode::getCode).contains("WELCOME5");
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "20.00", "5.00", "15.00");
        }

        @ParameterizedTest(name = "5.00 off {0}")
        @CsvSource({"5.01, 5.00, 0.01", "5.00, 5.00, 0.00", "3.00, 3.00, 0.00"})
        void theTotalIsNeverBelowZero(String subtotal, String discount, String total) {
            Cart cart = cartWorth(subtotal);

            cart.applyDiscountCode(fiveOff());

            assertAmounts(cart, BEFORE_THE_LAST_DAY, subtotal, discount, total);
        }

        @Test
        void aCodeThatExpiresInTheCartStaysThereAndTakesNothingOff() {
            Cart cart = cartWorth("20.00");
            cart.applyDiscountCode(tenPercent());

            assertAmounts(cart, noon(LAST_DAY), "20.00", "2.00", "18.00");
            assertThat(cart.isDiscountCodeExpired(noon(LAST_DAY))).isFalse();
            assertAmounts(cart, noon(LAST_DAY.plusDays(1)), "20.00", "0.00", "20.00");
            assertThat(cart.isDiscountCodeExpired(noon(LAST_DAY.plusDays(1)))).isTrue();
            assertThat(cart.getDiscountCode()).isPresent();
        }

        @Test
        void aCartWithoutACodeNeverHasAnExpiredOne() {
            // The API could say "no code, and it has expired" (ADR 0011). Also after an
            // expired code is removed.
            Cart cart = cartWorth("20.00");
            assertThat(cart.isDiscountCodeExpired(noon(LAST_DAY.plusDays(1)))).isFalse();

            cart.applyDiscountCode(tenPercent());
            cart.removeDiscountCode();

            assertThat(cart.isDiscountCodeExpired(noon(LAST_DAY.plusDays(1)))).isFalse();
        }

        @Test
        void removingTheCodeGivesTheSubtotalBack() {
            Cart cart = cartWorth("20.00");
            cart.applyDiscountCode(tenPercent());

            assertThat(cart.removeDiscountCode()).isTrue();

            assertThat(cart.getDiscountCode()).isEmpty();
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "20.00", "0.00", "20.00");
            // There is nothing left to remove.
            assertThat(cart.removeDiscountCode()).isFalse();
        }

        @Test
        void removingTheLastRecordKeepsTheCode() {
            Cart cart = cartWorth("20.00");
            cart.applyDiscountCode(fiveOff());

            cart.remove(1L);

            assertThat(cart.getDiscountCode()).isPresent();
            assertAmounts(cart, BEFORE_THE_LAST_DAY, "0.00", "0.00", "0.00");
        }
    }
}
