package io.github.carlosolles.vinylshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * One record in a {@link Cart} and how many copies of it (table {@code cart_line},
 * Task 21). Created and changed only through its cart, which keeps the rules: one
 * line per record and a quantity of at least 1.
 *
 * <p>The line refers to the catalogue record rather than copying its price, so the
 * cart always shows the current price; stock is not checked in v1 (stock control
 * is v2).
 */
@Entity
@Table(name = "cart_line")
public class CartLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    // Lazy: a caller that needs every record (the total, a DTO) loads them in one
    // query inside its transaction; open-in-view is off (application.yml).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;

    @Column(nullable = false)
    private int quantity;

    /** For JPA only. */
    protected CartLine() {}

    CartLine(Cart cart, Record record, int quantity) {
        this.cart = cart;
        this.record = record;
        this.quantity = quantity;
    }

    public Record getRecord() {
        return record;
    }

    public int getQuantity() {
        return quantity;
    }

    void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /** Whether this line holds the record with {@code recordId}. */
    boolean holds(long recordId) {
        // getId() on a lazy proxy reads the foreign key without loading the record.
        return record.getId() == recordId;
    }

    /**
     * Price times quantity, unrounded: the cart rounds the sum once, and the API
     * formats this one as the line total.
     */
    public BigDecimal amount() {
        return record.getPrice().multiply(BigDecimal.valueOf(quantity));
    }
}
