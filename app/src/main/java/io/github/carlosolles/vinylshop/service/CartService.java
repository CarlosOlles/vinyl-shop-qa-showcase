package io.github.carlosolles.vinylshop.service;

import io.github.carlosolles.vinylshop.api.error.InvalidRequestException;
import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The cart use cases (Task 22, issue #12): create, read, add a record, change a
 * quantity, remove a record. The rules on lines, quantities and the total are in
 * {@link Cart}; this class loads what they need, defines the transactions and turns
 * "there is no such thing" into a 404.
 *
 * <p>Every method returns the whole cart with its lines and their records loaded:
 * the caller reads them after the transaction has ended, when nothing can be loaded
 * any more (open-in-view is off).
 *
 * <p>Changes read the cart with {@link CartRepository#findForUpdate}, so two
 * simultaneous requests for one cart (a double click, two tabs) run one after the
 * other and both count.
 *
 * <p>Quantities below 1 are rejected by Spring MVC in the controller before this
 * class is called; {@link Cart} refuses them again as a programming error.
 */
@Service
@Transactional
public class CartService {

    private final CartRepository carts;
    private final RecordRepository records;

    public CartService(CartRepository carts, RecordRepository records) {
        this.carts = carts;
        this.records = records;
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
     * @throws InvalidRequestException when the item's quantity would no longer fit an {@code int}
     */
    public Cart addItem(UUID cartId, long recordId, int quantity) {
        Cart cart = cartToChange(cartId);
        Record record =
                records.findById(recordId).orElseThrow(() -> new ResourceNotFoundException("Record", recordId));
        try {
            cart.add(record, quantity);
        } catch (ArithmeticException overflow) {
            // Two valid requests can add up to too much; that is the client's
            // input, not a server error.
            throw new InvalidRequestException("quantity of record " + recordId + " in the cart must not exceed "
                    + Integer.MAX_VALUE + ".");
        }
        return cart;
    }

    /**
     * Sets the quantity of a record that is in the cart.
     *
     * @throws ResourceNotFoundException when the cart does not exist or does not hold the record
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
