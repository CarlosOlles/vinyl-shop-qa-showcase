package io.github.carlosolles.vinylshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A code that lowers the price of a cart (table {@code discount_code}, Task 85, issue
 * #133): a whole percentage or a fixed amount, until a last valid day. The rules are in
 * docs/api-conventions.md, section 10.
 *
 * <p>As in {@link Record}, the rules on the data (exactly one of the two kinds, a
 * percentage from 1 to 100, an amount above 0.00, capital letters) are constraints of
 * {@code V5__create_discount_code.sql}. The shop only reads codes; it never creates one.
 */
@Entity
@Table(name = "discount_code")
public class DiscountCode {

    /** The last day ends at midnight here, wherever the server runs. */
    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Madrid");

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final int MONEY_SCALE = 2;

    /** Any Unicode whitespace, as in {@link SearchTermNormaliser}: also a pasted non-breaking space. */
    private static final Pattern WHITESPACE = Pattern.compile("(?U)\\s");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String code;

    /** {@code null} when the code takes off a fixed amount. */
    private Integer percentage;

    /** {@code null} when the code takes off a percentage. */
    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "last_day", nullable = false)
    private LocalDate lastDay;

    /** For JPA only. */
    protected DiscountCode() {}

    private DiscountCode(String code, Integer percentage, BigDecimal amount, LocalDate lastDay) {
        this.code = code;
        this.percentage = percentage;
        this.amount = amount;
        this.lastDay = lastDay;
    }

    /** A code that takes off {@code percentage} % of the subtotal, up to and including {@code lastDay}. */
    public static DiscountCode ofPercentage(String code, int percentage, LocalDate lastDay) {
        return new DiscountCode(code, percentage, null, lastDay);
    }

    /** A code that takes off a fixed amount, up to and including {@code lastDay}. */
    public static DiscountCode ofAmount(String code, BigDecimal amount, LocalDate lastDay) {
        return new DiscountCode(code, null, amount, lastDay);
    }

    /**
     * What a person typed, in the way codes are stored: in capital letters and without the
     * spaces around it. Empty when it only has spaces.
     */
    public static String normalise(String typed) {
        // ROOT: with the server's own language, a Turkish one would turn "i" into "\u0130".
        return WHITESPACE.matcher(typed).replaceAll(" ").strip().toUpperCase(Locale.ROOT);
    }

    /** In capital letters, as the shopper sees it. */
    public String getCode() {
        return code;
    }

    /** Whether the last valid day, in Madrid time, is over at {@code now}. */
    public boolean isExpiredAt(Instant now) {
        return LocalDate.ofInstant(now, SHOP_ZONE).isAfter(lastDay);
    }

    /**
     * What this code takes off {@code subtotal}, whether it has expired or not: the
     * percentage, rounded once, HALF_EVEN, to two decimals; or the fixed amount, but never
     * more than the subtotal.
     */
    BigDecimal discountOn(BigDecimal subtotal) {
        if (percentage != null) {
            return subtotal.multiply(BigDecimal.valueOf(percentage))
                    .divide(ONE_HUNDRED, MONEY_SCALE, RoundingMode.HALF_EVEN);
        }
        return amount.min(subtotal);
    }
}
