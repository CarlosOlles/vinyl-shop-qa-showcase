package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.domain.Record;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A cart as the API shows it: the answer of every cart endpoint, so the client
 * never computes an amount or makes a second request (docs/api-conventions.md,
 * section 8).
 *
 * <p>Every amount is a decimal string with exactly two decimals (docs/api-conventions.md,
 * section 4), and the discount is explained in section 10.
 *
 * <p>The examples are one cart with a code of 10%. None of its amounts ends in 0, because
 * swagger-core reads an example as JSON: "6.00" would be the number 6.0, and the spec would
 * show "6.0", which breaks the pattern. {@code CartApiDocsTest} checks it.
 *
 * @param discountCode {@code null} when the cart has no code
 */
@Schema(name = "Cart", description = "An anonymous cart with its items, its discount code and its amounts.")
public record CartDto(
        @Schema(requiredMode = REQUIRED, description = "Random id, the only key to the cart.") UUID id,
        @Schema(requiredMode = REQUIRED, description = "One item per record, in the order they were added; may be empty.")
        List<ItemDto> items,
        @Schema(
                requiredMode = REQUIRED,
                description = "Sum of the line totals, as a decimal string with exactly two decimals.",
                pattern = RecordDto.PRICE_PATTERN,
                example = "52.47")
        String subtotal,
        @Schema(
                requiredMode = REQUIRED,
                nullable = true,
                description = "Discount code of the cart, also when it has expired; null when it has none.",
                example = "VINYL10")
        @Nullable String discountCode,
        @Schema(
                requiredMode = REQUIRED,
                description = "Whether the discount code has expired, so it takes nothing off; false without a code.",
                example = "false")
        boolean discountCodeExpired,
        @Schema(
                requiredMode = REQUIRED,
                description = "What the discount code takes off the subtotal, as a decimal string with exactly two "
                        + "decimals. Never negative.",
                pattern = RecordDto.PRICE_PATTERN,
                example = "5.25")
        String discount,
        @Schema(
                requiredMode = REQUIRED,
                description = "What the shopper pays: subtotal minus discount, as a decimal string with exactly two "
                        + "decimals.",
                pattern = RecordDto.PRICE_PATTERN,
                example = "47.22")
        String total) {

    /**
     * Maps a saved cart as it is at {@code now}, which decides whether its code has expired.
     * Its lines, their records and its code must be loaded.
     */
    public static CartDto from(Cart cart, Instant now) {
        return new CartDto(
                cart.getId(),
                cart.getLines().stream().map(ItemDto::from).toList(),
                RecordDto.money(cart.getSubtotal()),
                cart.getDiscountCode().map(DiscountCode::getCode).orElse(null),
                cart.isDiscountCodeExpired(now),
                RecordDto.money(cart.getDiscount(now)),
                RecordDto.money(cart.getTotal(now)));
    }

    /**
     * One record in the cart, with what a cart page shows about it. It has no id of
     * its own: the endpoints address an item by its {@code recordId}.
     */
    @Schema(name = "CartItem", description = "A record in the cart and how many copies of it.")
    public record ItemDto(
            @Schema(requiredMode = REQUIRED, description = "Id of the record; identifies the item in its cart.",
                    example = "42")
            long recordId,
            @Schema(requiredMode = REQUIRED, example = "Miles Davis") String artist,
            @Schema(requiredMode = REQUIRED, example = "Kind of Blue") String title,
            @Schema(
                    requiredMode = REQUIRED,
                    description = "Current price of one copy, as a decimal string with exactly two decimals.",
                    pattern = RecordDto.PRICE_PATTERN,
                    example = "17.49")
            String price,
            @Schema(requiredMode = REQUIRED, minimum = "1", example = "3") int quantity,
            @Schema(
                    requiredMode = REQUIRED,
                    description = "Price times quantity, as a decimal string with exactly two decimals.",
                    pattern = RecordDto.PRICE_PATTERN,
                    example = "52.47")
            String lineTotal) {

        static ItemDto from(CartLine line) {
            Record record = line.getRecord();
            return new ItemDto(
                    record.getId(),
                    record.getArtist(),
                    record.getTitle(),
                    RecordDto.money(record.getPrice()),
                    line.getQuantity(),
                    RecordDto.money(line.amount()));
        }
    }
}
