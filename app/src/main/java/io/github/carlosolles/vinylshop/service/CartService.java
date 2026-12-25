package io.github.carlosolles.vinylshop.service;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.domain.DiscountCodeExpiredException;
import io.github.carlosolles.vinylshop.domain.NotEnoughStockException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.DiscountCodeRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The cart use cases (Task 22, issue #12): create, read, add a record, change a
 * quantity, remove a record, and apply or remove a discount code (Task 86, issue #133).
 * The rules on lines, quantities, stock and the amounts are in {@link Cart}; this class loads what they need, defines the transactions and turns
 * "there is no such thing" into a 404.
 *
 * <p>Every method returns the whole cart with its lines and their records loaded:
 * the caller reads them after the transaction has ended, when nothing can be loaded
 * any more (open-in-view is off).
 *
 * <p>Changes read the cart with {@link CartRepository#findForUpdate}, so two
 * simultaneous requests for one cart (a double click, two tabs) run one after the
 * other, both count, and together they cannot pass the stock.
 *
 * <p>Quantities below 1 are rejected by Spring MVC in the controller before this
 * class is called; {@link Cart} refuses them again as a programming error.
 */
@Service
@Transactional
public class CartService {

    private final CartRepository carts;
    private final RecordRepository records;

    private final DiscountCodeRepository codes;
    private final Clock clock;

    public CartService(CartRepository carts, RecordRepository records, DiscountCodeRepository codes, Clock clock) {
        this.carts = carts;
        this.records = records;
        this.codes = codes;
        this.clock = clock;
    }

    /** Creates an empty cart; its random id is the only key to it. */
    public Cart createCart() {
        return carts.save(new Cart());
    }

    /** @throws ResourceNotFoundException when no cart has this id */
    @Transactional(readOnly = true)
    public Cart getCart(UUID cartId) {
        return carts.findWithLinesById(cartId).orElseThrow(() -> cartNotFound(cartId));
    }

    /**
     * Adds {@code quantity} copies of a record, on top of the ones already in the cart.
     *
     * @throws ResourceNotFoundException when the cart or the record does not exist
     * @throws NotEnoughStockException when the cart would hold more copies than the stock
     */
    public Cart addItem(UUID cartId, long recordId, int quantity) {
        Cart cart = cartToChange(cartId);
        Record record =
                records.findById(recordId).orElseThrow(() -> new ResourceNotFoundException("Record", recordId));
        cart.add(record, quantity);
        return cart;
    }

    /**
     * Sets the quantity of a record that is in the cart.
     *
     * @throws ResourceNotFoundException when the cart does not exist or does not hold the record
     * @throws NotEnoughStockException when it raises the quantity above the stock
     */
    public Cart changeQuantity(UUID cartId, long recordId, int quantity) {
        Cart cart = cartToChange(cartId);
        if (!cart.changeQuantity(recordId, quantity)) {
            throw itemNotFound(recordId);
        }
        return cart;
    }

    /**
     * Takes a record out of the cart, whatever its quantity.
     *
     * @throws ResourceNotFoundException when the cart does not exist or does not hold the record
     */
    public Cart removeItem(UUID cartId, long recordId) {
        Cart cart = cartToChange(cartId);
        if (!cart.remove(recordId)) {
            throw itemNotFound(recordId);
        }
        return cart;
    }

    /**
     * Gives the cart a discount code, instead of the one it had. A refused code leaves the
     * cart as it was.
     *
     * @param code as {@link DiscountCode#normalise} returns it
     * @throws ResourceNotFoundException when the cart or the code does not exist
     * @throws DiscountCodeExpiredException when the last day of the code is over
     */
    public Cart applyDiscountCode(UUID cartId, String code) {
        Cart cart = cartToChange(cartId);
        DiscountCode found =
                findCode(code).orElseThrow(() -> new ResourceNotFoundException("Discount code", code));
        if (found.isExpiredAt(clock.instant())) {
            throw new DiscountCodeExpiredException(found);
        }
        cart.applyDiscountCode(found);
        return cart;
    }

    /**
     * Takes the discount code out of the cart.
     *
     * @throws ResourceNotFoundException when the cart does not exist or has no code
     */
    public Cart removeDiscountCode(UUID cartId) {
        Cart cart = cartToChange(cartId);
        if (!cart.removeDiscountCode()) {
            throw new ResourceNotFoundException("The cart has no discount code.");
        }
        return cart;
    }

    /**
     * PostgreSQL refuses a text with a null character, which would end as a 500. It cannot
     * store one either, so no code has it.
     */
    private Optional<DiscountCode> findCode(String code) {
        return code.indexOf('\0') >= 0 ? Optional.empty() : codes.findByCode(code);
    }

    private Cart cartToChange(UUID cartId) {
        return carts.findForUpdate(cartId).orElseThrow(() -> cartNotFound(cartId));
    }

    private static ResourceNotFoundException cartNotFound(UUID cartId) {
        return new ResourceNotFoundException("Cart", cartId);
    }

    /** "Cart item", not "Record": the record may well exist in the catalogue. */
    private static ResourceNotFoundException itemNotFound(long recordId) {
        return new ResourceNotFoundException("Cart item", recordId);
    }
}
