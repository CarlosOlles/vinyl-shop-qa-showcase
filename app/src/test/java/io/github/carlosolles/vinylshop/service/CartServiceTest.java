package io.github.carlosolles.vinylshop.service;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import io.github.carlosolles.vinylshop.api.error.ResourceNotFoundException;
import io.github.carlosolles.vinylshop.domain.Cart;
import io.github.carlosolles.vinylshop.domain.CartLine;
import io.github.carlosolles.vinylshop.domain.NotEnoughStockException;
import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * The cart use cases (Task 22, issue #12): what each one does to the cart and which
 * exception it ends in when the cart, the record or the item does not exist.
 *
 * <p><b>Layer:</b> unit (plain JUnit + Mockito, no Spring context, no database).
 *
 * <p><b>Risk covered:</b> an unknown cart or record that ends as anything but the
 * 404 exception, or whose message names the wrong thing; changing or removing a
 * record that is not in the cart and being told it worked (the domain only returns
 * {@code false}); a use case that forgets to apply the change, applies it to the
 * wrong line or returns something other than the changed cart; a quantity overflow
 * that would surface as a 500; a change made on a cart that was not locked; more
 * copies than the stock (Task 83, issue #132).
 *
 * <p><b>Why this layer:</b> these are decisions made in the service. PIT mutates
 * {@code service} with unit tests only (Task 33), so each one needs a test here.
 * The arithmetic belongs to {@code CartTest}, and what the lock and the queries do
 * in PostgreSQL to {@code CartServiceIntegrationTest}.
 *
 * <p><b>Real vs mocked:</b> the service, {@link Cart} and {@link Record} are real;
 * the two repositories are Mockito mocks. Only {@code findForUpdate} is stubbed for
 * the changing use cases, so a change to a cart read without the lock finds no cart
 * and fails.
 */
@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final UUID CART_ID = UUID.fromString("3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44");

    @Mock
    private CartRepository carts;

    @Mock
    private RecordRepository records;

    private CartService service;

    @BeforeEach
    void setUp() {
        service = new CartService(carts, records);
    }

    /** A record as loaded from the catalogue; only the database assigns ids, so the test sets it. */
    private static Record persistedRecord(long id, String price) {
        Record record = aRecord().withPrice(price).build();
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }

    @Test
    void createCartSavesAnEmptyCartAndReturnsTheSavedOne() {
        Cart saved = new Cart();
        when(carts.save(any(Cart.class))).thenReturn(saved);

        assertThat(service.createCart()).isSameAs(saved);
        assertThat(saved.getLines()).isEmpty();
    }

    @Test
    void getCartReturnsTheCart() {
        Cart cart = new Cart();
        when(carts.findWithLinesById(CART_ID)).thenReturn(Optional.of(cart));

        assertThat(service.getCart(CART_ID)).isSameAs(cart);
    }

    @Test
    void getUnknownCartIsNotFound() {
        when(carts.findWithLinesById(CART_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCart(CART_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart " + CART_ID + " was not found.");
    }

    @Test
    void addItemAddsTheRecordAndReturnsTheCart() {
        Cart cart = lockedCart();
        when(records.findById(7L)).thenReturn(Optional.of(persistedRecord(7, "19.99")));

        Cart returned = service.addItem(CART_ID, 7, 2);

        assertThat(returned).isSameAs(cart);
        assertThat(cart.getLines())
                .extracting(line -> line.getRecord().getId(), CartLine::getQuantity)
                .containsExactly(tuple(7L, 2));
    }

    @Test
    void addItemAlreadyInTheCartRaisesItsQuantity() {
        Cart cart = lockedCart();
        cart.add(persistedRecord(7, "19.99"), 1);
        when(records.findById(7L)).thenReturn(Optional.of(persistedRecord(7, "19.99")));

        service.addItem(CART_ID, 7, 1);

        assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(2);
    }

    @Test
    void addItemRefusesARecordWithStock0() {
        // The rule itself is tested in CartTest. Here, that the service uses the stock of
        // the record it loaded and lets the refusal through.
        Cart cart = lockedCart();
        Record soldOut = aRecord().withStock(0).build();
        ReflectionTestUtils.setField(soldOut, "id", 7L);
        when(records.findById(7L)).thenReturn(Optional.of(soldOut));

        assertThatThrownBy(() -> service.addItem(CART_ID, 7, 1))
                .isInstanceOf(NotEnoughStockException.class)
                .hasMessage("\"Test Title\" is sold out.");
        assertThat(cart.getLines()).isEmpty();
    }

    @Test
    void addItemToUnknownCartIsNotFound() {
        when(carts.findForUpdate(CART_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addItem(CART_ID, 7, 1))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart " + CART_ID + " was not found.");
    }

    @Test
    void addUnknownRecordIsNotFoundAndLeavesTheCartUnchanged() {
        Cart cart = lockedCart();
        when(records.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addItem(CART_ID, 999, 1))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Record 999 was not found.");
        assertThat(cart.getLines()).isEmpty();
    }

    @Test
    void addItemBeyondTheLargestQuantityIsRefusedLikeAnyOtherAboveTheStock() {
        // Edge case: each request is valid on its own, but the sum does not fit an int.
        // Any other exception than this one would be a 500.
        Cart cart = lockedCart();
        Record record = aRecord().withStock(Integer.MAX_VALUE).build();
        ReflectionTestUtils.setField(record, "id", 7L);
        cart.add(record, Integer.MAX_VALUE);
        when(records.findById(7L)).thenReturn(Optional.of(record));

        assertThatThrownBy(() -> service.addItem(CART_ID, 7, 1))
                .isInstanceOf(NotEnoughStockException.class)
                .hasMessage("Only 2147483647 copies of \"Test Title\" are in stock.");
        assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void changeQuantitySetsItAndReturnsTheCart() {
        Cart cart = lockedCart();
        cart.add(persistedRecord(7, "19.99"), 1);
        cart.add(persistedRecord(8, "24.50"), 1);

        Cart returned = service.changeQuantity(CART_ID, 8, 4);

        assertThat(returned).isSameAs(cart);
        // Set, not added; and only on the line asked for.
        assertThat(cart.getLines()).extracting(CartLine::getQuantity).containsExactly(1, 4);
    }

    @Test
    void changeQuantityOfUnknownCartIsNotFound() {
        when(carts.findForUpdate(CART_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeQuantity(CART_ID, 7, 2))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart " + CART_ID + " was not found.");
    }

    @Test
    void changeQuantityOfARecordNotInTheCartIsNotFound() {
        Cart cart = lockedCart();
        cart.add(persistedRecord(7, "19.99"), 1);

        assertThatThrownBy(() -> service.changeQuantity(CART_ID, 8, 2))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart item 8 was not found.");
        assertThat(cart.getLines()).singleElement().extracting(CartLine::getQuantity).isEqualTo(1);
    }

    @Test
    void removeItemRemovesOnlyThatRecordAndReturnsTheCart() {
        Cart cart = lockedCart();
        cart.add(persistedRecord(7, "19.99"), 1);
        cart.add(persistedRecord(8, "24.50"), 1);

        Cart returned = service.removeItem(CART_ID, 7);

        assertThat(returned).isSameAs(cart);
        assertThat(cart.getLines()).extracting(line -> line.getRecord().getId()).containsExactly(8L);
    }

    @Test
    void removeItemFromUnknownCartIsNotFound() {
        when(carts.findForUpdate(CART_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeItem(CART_ID, 7))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart " + CART_ID + " was not found.");
    }

    @Test
    void removeARecordNotInTheCartIsNotFound() {
        lockedCart();

        assertThatThrownBy(() -> service.removeItem(CART_ID, 7))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Cart item 7 was not found.");
    }

    /** An empty cart that the repository returns only through the locking read. */
    private Cart lockedCart() {
        Cart cart = new Cart();
        when(carts.findForUpdate(CART_ID)).thenReturn(Optional.of(cart));
        return cart;
    }
}
