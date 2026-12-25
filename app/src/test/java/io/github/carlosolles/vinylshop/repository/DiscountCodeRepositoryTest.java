package io.github.carlosolles.vinylshop.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * The {@code discount_code} table: its mapping, its constraints and the codes of the seed
 * (Task 85, issue #133). The code of a cart is in {@code CartRepositoryTest}.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}) on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> a code that nobody could apply (small letters, spaces), one
 * without a discount or with two, a percentage or an amount out of its limits, a seed that
 * loses the case that a later test needs, and a seed code that expires by itself and turns
 * the tests red one day.
 *
 * <p><b>Why this layer:</b> the constraints and the seed only exist in the real engine.
 * The arithmetic and the last day are unit-tested in {@code DiscountCodeTest}.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked: Flyway, Hibernate and PostgreSQL in
 * Testcontainers ({@link PostgresTestcontainer}). Each test is rolled back.
 */
@DataJpaTest
// Keep the container's datasource instead of looking for an embedded one (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class DiscountCodeRepositoryTest {

    private static final LocalDate LAST_DAY = LocalDate.of(2027, 1, 31);

    @Autowired
    private DiscountCodeRepository repository;

    @Autowired
    private CartRepository carts;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    private void insert(String code, Integer percentage, BigDecimal amount) {
        jdbc.update(
                "INSERT INTO discount_code (code, percentage, amount, last_day) VALUES (?, ?, ?, ?)",
                code,
                percentage,
                amount,
                LAST_DAY);
    }

    @Test
    void bothKindsOfCodeAreReadBackAsTheyWereSaved() {
        repository.saveAndFlush(DiscountCode.ofPercentage("TEST25", 25, LAST_DAY));
        repository.saveAndFlush(DiscountCode.ofAmount("TESTAMOUNT", new BigDecimal("7.50"), LAST_DAY));
        entityManager.clear();

        assertThat(repository.findByCode("TEST25").orElseThrow())
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(DiscountCode.ofPercentage("TEST25", 25, LAST_DAY));
        assertThat(repository.findByCode("TESTAMOUNT").orElseThrow())
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(DiscountCode.ofAmount("TESTAMOUNT", new BigDecimal("7.50"), LAST_DAY));
    }

    @Test
    void anUnknownCodeIsNotFound() {
        assertThat(repository.findByCode("NOPE")).isEmpty();
    }

    @ParameterizedTest(name = "{0}: percentage {1}, amount {2}")
    @CsvSource({"VINYL10, 10,", "VINYL15, 15,", "WELCOME5, , 5.00", "GIFT20, , 20.00", "SUMMER10, 10,"})
    void theSeedHasOneCodeForEachCase(String code, Integer percentage, BigDecimal amount) {
        assertThat(repository.findByCode(code)).get().satisfies(found -> {
            assertThat(ReflectionTestUtils.getField(found, "percentage")).isEqualTo(percentage);
            assertThat(ReflectionTestUtils.getField(found, "amount")).isEqualTo(amount);
        });
    }

    @Test
    void noCodeOfTheSeedExpiresByItself() {
        // Only the one that has already expired is expired a century from now, too.
        Instant pastTheLifeOfTheProject = Instant.parse("2126-01-01T00:00:00Z");
        Instant beforeTheProject = Instant.parse("2026-01-01T00:00:00Z");

        assertThat(repository.findAll())
                .filteredOn(code -> code.isExpiredAt(pastTheLifeOfTheProject))
                .extracting(DiscountCode::getCode)
                .containsExactly("SUMMER10");
        assertThat(repository.findByCode("SUMMER10").orElseThrow().isExpiredAt(beforeTheProject)).isTrue();
    }

    @Test
    void theFixedAmountsOfTheSeedAreBelowAndAboveTheCheapestRecord() {
        BigDecimal cheapest = jdbc.queryForObject("SELECT min(price) FROM record", BigDecimal.class);

        // One code always leaves something to pay; the other one can reach a total of 0.00.
        assertThat(cheapest).isBetween(new BigDecimal("5.01"), new BigDecimal("19.99"));
    }

    @ParameterizedTest(name = "\"{0}\"")
    // The space at the start is what the shopper may type and the shop takes off.
    @ValueSource(strings = {"", " ", "vinyl20", " VINYL20", "VINYL 20", "VINYL-20"})
    void databaseRejectsACodeThatCouldNotBeFound(String code) {
        assertThatThrownBy(() -> insert(code, 20, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("discount_code_code_format");
    }

    @Test
    void databaseRejectsTheSameCodeTwice() {
        assertThatThrownBy(() -> insert("VINYL10", 20, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("discount_code_code_unique");
    }

    @ParameterizedTest(name = "{0}%")
    @ValueSource(ints = {-1, 0, 101})
    void databaseRejectsAPercentageOutsideOneToOneHundred(int percentage) {
        assertThatThrownBy(() -> insert("TESTRANGE", percentage, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("discount_code_percentage_range");
    }

    @ParameterizedTest(name = "percentage {0}, amount {1}")
    @CsvSource({"1,", "100,", ", 0.01"})
    void databaseAcceptsTheLimits(Integer percentage, BigDecimal amount) {
        insert("TESTLIMIT", percentage, amount);

        assertThat(repository.findByCode("TESTLIMIT")).isPresent();
    }

    @ParameterizedTest(name = "amount {0}")
    @ValueSource(strings = {"0.00", "-5.00"})
    void databaseRejectsAnAmountThatIsNotPositive(BigDecimal amount) {
        assertThatThrownBy(() -> insert("TESTAMOUNT", null, amount))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("discount_code_amount_positive");
    }

    @ParameterizedTest(name = "percentage {0}, amount {1}")
    @CsvSource({",", "10, 5.00"})
    void databaseRejectsACodeWithoutExactlyOneKindOfDiscount(Integer percentage, BigDecimal amount) {
        assertThatThrownBy(() -> insert("TESTKIND", percentage, amount))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("discount_code_one_kind");
    }

    @Test
    void databaseRejectsDeletingACodeThatACartHas() {
        Cart cart = new Cart();
        cart.applyDiscountCode(repository.findByCode("VINYL10").orElseThrow());
        carts.saveAndFlush(cart);

        // The cart would lose its discount without anybody telling the shopper.
        assertThatThrownBy(() -> jdbc.update("DELETE FROM discount_code WHERE code = 'VINYL10'"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("cart_discount_code_fk");
    }
}
