package io.github.carlosolles.vinylshop.repository;

import io.github.carlosolles.vinylshop.domain.Cart;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * Cart persistence (Task 21). Lines are saved, updated and deleted through their
 * {@link Cart} (cascade and orphan removal), so there is no repository for them.
 *
 * <p>The service reads carts with the two methods below rather than
 * {@code findById}, which loads neither the lines nor their records (Task 22).
 */
public interface CartRepository extends JpaRepository<Cart, UUID> {

    /**
     * The cart with its lines, their records and its discount code, in one query:
     * showing a cart needs all of them, and loading them lazily would take one query
     * per line. Left joins, so an empty cart and one without a code are found too.
     */
    @Query("select c from Cart c left join fetch c.lines l left join fetch l.record left join fetch c.discountCode"
            + " where c.id = :id")
    Optional<Cart> findWithLinesById(UUID id);

    /**
     * The same cart, for a change: its row stays locked until the transaction ends,
     * so a second change to the same cart waits for the first one to commit. Without
     * the lock, two simultaneous adds of a new record would both insert a line and
     * the second would fail at commit on {@code cart_line_one_per_record}, and two
     * changes to one line would lose one of them.
     *
     * <p>Two statements on purpose. A single locking query that also joins the lines
     * would, after waiting, return the lines as they were before the wait: under
     * READ COMMITTED PostgreSQL re-reads only the locked row, while every new
     * statement sees what has been committed by then.
     * https://www.postgresql.org/docs/18/transaction-iso.html#XACT-READ-COMMITTED
     */
    default Optional<Cart> findForUpdate(UUID id) {
        return lockById(id).flatMap(locked -> findWithLinesById(id));
    }

    /** Locks the cart's row; use {@link #findForUpdate}, which also loads the lines. */
    // https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.id = :id")
    Optional<Cart> lockById(UUID id);
}
