package io.github.carlosolles.vinylshop.controller;

import io.github.carlosolles.vinylshop.controller.dto.AddCartItemRequest;
import io.github.carlosolles.vinylshop.controller.dto.CartDto;
import io.github.carlosolles.vinylshop.controller.dto.ChangeCartItemQuantityRequest;
import io.github.carlosolles.vinylshop.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The anonymous cart: {@code /api/carts} and its items (Task 22, issue #12).
 *
 * <p>Every endpoint answers with the whole cart, total included. An item is
 * addressed by the id of its record, because a cart has one item per record.
 * Malformed ids and invalid bodies are rejected by Spring MVC (400) before the
 * service is called; unknown carts, records and items are the service's
 * {@code ResourceNotFoundException} (404), and too few copies in stock are the domain's
 * {@code NotEnoughStockException} (409). See docs/api-conventions.md, sections 3,
 * 7, 8 and 10.
 */
@RestController
@RequestMapping(path = "/api/carts", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Cart", description = "Anonymous shopping carts.")
public class CartController {

    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @PostMapping
    @Operation(
            summary = "Create an empty cart",
            description = "Takes no body. Keep the id of the answer: it is the only way back to the cart.")
    @ApiResponse(
            responseCode = "201",
            description = "The new cart.",
            headers = @Header(
                    name = "Location",
                    description = "Path of the new cart.",
                    schema = @Schema(type = "string", format = "uri-reference")))
    public ResponseEntity<CartDto> createCart() {
        CartDto cart = CartDto.from(carts.createCart());
        // A path without scheme and host: valid in Location (RFC 9110, section
        // 10.2.2), and right whatever proxy the app runs behind.
        // https://www.rfc-editor.org/rfc/rfc9110#section-10.2.2
        return ResponseEntity.created(URI.create("/api/carts/" + cart.id())).body(cart);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a cart with its items and total")
    @ApiResponse(responseCode = "200", description = "The cart.")
    @ApiResponse(
            responseCode = "400",
            description = "id is not a UUID.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "No cart has this id.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public CartDto getCart(
            @Parameter(description = "Cart id.")
            @PathVariable("id") UUID cartId) {
        return CartDto.from(carts.getCart(cartId));
    }

    @PostMapping("/{id}/items")
    @Operation(
            summary = "Add a record to a cart",
            description = "If the record is already in the cart, the quantity is added to its item, so "
                    + "repeating the request adds again. The item cannot get more copies than the record's "
                    + "stock, counting the ones already in the cart. A cart does not reserve them.")
    @ApiResponse(responseCode = "200", description = "The cart after the change.")
    @ApiResponse(
            responseCode = "400",
            description = "id is not a UUID, recordId or quantity is missing or not an integer, or quantity "
                    + "is below 1 or above the largest 32-bit integer.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "The cart or the record does not exist.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Not enough copies in stock; the cart does not change. The detail says how many there are.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public CartDto addItem(
            @Parameter(description = "Cart id.")
            @PathVariable("id") UUID cartId,
            @Valid @RequestBody AddCartItemRequest item) {
        return CartDto.from(carts.addItem(cartId, item.recordId(), item.quantity()));
    }

    @PutMapping("/{id}/items/{recordId}")
    @Operation(
            summary = "Change the quantity of a record in a cart",
            description = "Sets the quantity; to take the record out, delete the item. The quantity cannot be "
                    + "raised above the record's stock. An item that already has more copies can be lowered.")
    @ApiResponse(responseCode = "200", description = "The cart after the change.")
    @ApiResponse(
            responseCode = "400",
            description = "id is not a UUID, recordId is not a 64-bit integer, or quantity is missing, not an "
                    + "integer, below 1 or above the largest 32-bit integer.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "The cart does not exist or does not hold this record.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Not enough copies in stock; the cart does not change. The detail says how many there are.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public CartDto changeQuantity(
            @Parameter(description = "Cart id.")
            @PathVariable("id") UUID cartId,
            @Parameter(description = "Id of a record in the cart.", example = "42")
            @PathVariable long recordId,
            @Valid @RequestBody ChangeCartItemQuantityRequest change) {
        return CartDto.from(carts.changeQuantity(cartId, recordId, change.quantity()));
    }

    @DeleteMapping("/{id}/items/{recordId}")
    @Operation(
            summary = "Remove a record from a cart",
            description = "Removes the item whatever its quantity. Repeating the request is a 404: the item is "
                    + "already gone.")
    @ApiResponse(responseCode = "200", description = "The cart after the change.")
    @ApiResponse(
            responseCode = "400",
            description = "id is not a UUID or recordId is not a 64-bit integer.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "The cart does not exist or does not hold this record.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                    schema = @Schema(implementation = ProblemDetail.class)))
    public CartDto removeItem(
            @Parameter(description = "Cart id.")
            @PathVariable("id") UUID cartId,
            @Parameter(description = "Id of a record in the cart.", example = "42")
            @PathVariable long recordId) {
        return CartDto.from(carts.removeItem(cartId, recordId));
    }
}
