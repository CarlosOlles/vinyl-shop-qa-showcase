package io.github.carlosolles.vinylshop.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What a discount code takes off and until when (Task 85, issue #133;
 * docs/api-conventions.md, section 10).
 *
 * <p><b>Layer:</b> unit (plain JUnit, no Spring context, no database).
 *
 * <p><b>Risk covered:</b> a percentage rounded with another rule (HALF_UP is the usual
 * slip), a fixed amount that makes the total negative, a last day that is not included,
 * a day that ends at midnight in UTC or in the time zone of the server instead of
 * Madrid, and a valid code that is not found because of how it was typed.
 *
 * <p><b>Why this layer:</b> arithmetic and dates. How the code changes the amounts of a
 * cart is in {@code CartTest}, and the constraints on the table in
 * {@code DiscountCodeRepositoryTest}.
 *
 * <p><b>Real vs mocked:</b> real {@link DiscountCode} objects; the moment comes from a
 * fixed {@link Clock}, never from the time of the run.
 */
class DiscountCodeTest {

    private static final LocalDate LAST_DAY = LocalDate.of(2027, 1, 31);

    /** The current moment, on a day when the clocks of Madrid show {@code time}. */
    private static Instant inMadrid(LocalDateTime time) {
        ZoneId madrid = ZoneId.of("Europe/Madrid");
        return Clock.fixed(time.atZone(madrid).toInstant(), madrid).instant();
    }

    @ParameterizedTest(name = "{1}% of {0} is {2}")
    @CsvSource({
        "59.97, 10, 6.00",
        // Halves of a cent: to the even digit. HALF_UP would give 3.23 in the last one.
        "24.90, 15, 3.74",
        "22.50, 15, 3.38",
        "21.50, 15, 3.22",
        // The limits of a percentage, and an empty cart.
        "50.00, 1, 0.50",
        "50.00, 100, 50.00",
        "0.00, 10, 0.00"
    })
    void aPercentageIsRoundedHalfEvenToTwoDecimals(BigDecimal subtotal, int percentage, String discount) {
        DiscountCode code = DiscountCode.ofPercentage("VINYL", percentage, LAST_DAY);

        // toString: the two decimals are part of the amount.
        assertThat(code.discountOn(subtotal)).hasToString(discount);
    }

    @ParameterizedTest(name = "5.00 off {0} is {1}")
    // Below, equal to and above the subtotal, and an empty cart.
    @CsvSource({"50.00, 5.00", "5.00, 5.00", "3.00, 3.00", "0.00, 0.00"})
    void aFixedAmountIsNeverMoreThanTheSubtotal(BigDecimal subtotal, String discount) {
        DiscountCode code = DiscountCode.ofAmount("WELCOME5", new BigDecimal("5.00"), LAST_DAY);

        assertThat(code.discountOn(subtotal)).hasToString(discount);
    }

    @ParameterizedTest(name = "last day {0}, at {1} in Madrid: expired = {2}")
    // Madrid is one hour ahead of UTC in winter and two in summer, so at 00:00 it is still
    // the last day in UTC, and in July also with a fixed +01:00.
    @CsvSource({
        "2027-01-31, 2027-01-31T00:00:00, false",
        "2027-01-31, 2027-01-31T23:59:59, false",
        "2027-01-31, 2027-02-01T00:00:00, true",
        "2027-07-31, 2027-07-31T23:59:59, false",
        "2027-07-31, 2027-08-01T00:00:00, true"
    })
    void theLastDayIsIncludedInMadridTime(LocalDate lastDay, LocalDateTime time, boolean expired) {
        DiscountCode code = DiscountCode.ofPercentage("VINYL10", 10, lastDay);

        assertThat(code.isExpiredAt(inMadrid(time))).isEqualTo(expired);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    // Edge case: a code pasted from a web page can bring a tab, a line break or a
    // non-breaking space, which String.strip() keeps.
    @ValueSource(strings = {"VINYL10", "vinyl10", "  Vinyl10 ", "\tvinyl10\n", "\u00A0vinyl10\u00A0"})
    void capitalLettersAndSurroundingSpacesDoNotMatter(String typed) {
        assertThat(DiscountCode.normalise(typed)).isEqualTo("VINYL10");
    }

    @Test
    void spacesInsideACodeAreKept() {
        // Only the surrounding ones are ignored: "VINYL 10" is another code.
        assertThat(DiscountCode.normalise("vinyl 10")).isEqualTo("VINYL 10");
    }

    @Test
    void onlySpacesIsAnEmptyCode() {
        assertThat(DiscountCode.normalise(" \t\u00A0 ")).isEmpty();
    }

    @Test
    void capitalLettersDoNotDependOnTheLanguageOfTheServer() {
        // Edge case: in Turkish, the capital letter of "i" is "\u0130", so "vinyl10" would
        // not be found.
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertThat(DiscountCode.normalise("vinyl10")).isEqualTo("VINYL10");
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void theCodeIsKeptAsItWasGiven() {
        assertThat(DiscountCode.ofPercentage("VINYL10", 10, LAST_DAY).getCode()).isEqualTo("VINYL10");
        assertThat(DiscountCode.ofAmount("WELCOME5", new BigDecimal("5.00"), LAST_DAY).getCode())
                .isEqualTo("WELCOME5");
    }
}
