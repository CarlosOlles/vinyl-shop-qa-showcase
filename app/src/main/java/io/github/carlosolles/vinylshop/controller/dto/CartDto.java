package io.github.carlosolles.vinylshop.controller.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.Record;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * A cart as the API shows it: the answer of every cart endpoint, so the client
 * never computes an amount or makes a second request (docs/api-conventions.md,
 * section 8).
 *
 * @param total a decimal string with exactly two decimals, like every amount
 *     (docs/api-conventions.md, section 4)
 */
@Schema(name = "Cart", description = "An anonymous cart with its items and total.")
public record CartDto(
        @Schema(requiredMode = REQUIRED, description = "Random id, the only key to the cart.") UUID id,
        @Schema(requiredMode = REQUIRED, description = "One item per record, in the order they were added; may be empty.")
        List<ItemDto> items,
        @Schema(
                requiredMode = REQUIRED,
                description = "Sum of the line totals, as a decimal string with exactly two decimals.",
                pattern = RecordDto.PRICE_PATTERN,
                example = "84.47")
        String total) {

    /** Maps a saved cart; its lines and their records must be loaded. */
    public static CartDto from(Cart cart) {
        return new CartDto(
                cart.getId(),
                cart.getLines().stream().map(ItemDto::from).toList(),
                RecordDto.money(cart.getTotal()));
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
                    example = "19.99")
            String price,
            @Schema(requiredMode = REQUIRED, minimum = "1", example = "3") int quantity,
            @Schema(
                    requiredMode = REQUIRED,
                    description = "Price times quantity, as a decimal string with exactly two decimals.",
                    pattern = RecordDto.PRICE_PATTERN,
                    example = "59.97")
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
