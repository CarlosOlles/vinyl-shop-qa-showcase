-- V4: the anonymous cart (Task 21, issue #12). One cart row per browser (the
-- frontend keeps the id in localStorage) and one cart_line row per record in it.
--
-- As in V2, every rule the data must keep is a named constraint, so it holds for
-- every writer and a violation names the rule that broke. CartRepositoryTest checks
-- each one against a real PostgreSQL (ADR 0001); the same rules are enforced, and
-- unit-tested, in the domain class Cart.

CREATE TABLE cart (
    -- The id is the only key to an anonymous cart, so it must not be guessable:
    -- a random (version 4) UUID, never a sequence and never a time-based UUID
    -- (uuidv7 embeds a timestamp). The application generates it (Hibernate,
    -- UUID.randomUUID()); the default covers rows inserted with plain SQL.
    -- https://www.postgresql.org/docs/18/functions-uuid.html
    id  uuid  PRIMARY KEY DEFAULT gen_random_uuid()
);

CREATE TABLE cart_line (
    -- Also the display order: lines read back in the order records were added.
    id         bigint   GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cart_id    uuid     NOT NULL,
    record_id  bigint   NOT NULL,
    quantity   integer  NOT NULL,

    -- Lines live and die with their cart, also when a cart is deleted with SQL
    -- (e.g. a future cleanup of abandoned carts).
    CONSTRAINT cart_line_cart_fk   FOREIGN KEY (cart_id) REFERENCES cart (id) ON DELETE CASCADE,
    CONSTRAINT cart_line_record_fk FOREIGN KEY (record_id) REFERENCES record (id),
    -- Quantity 0 is not a line: removing a record deletes its line.
    CONSTRAINT cart_line_quantity_positive CHECK (quantity >= 1),
    -- One line per record: adding it again raises the quantity instead.
    -- Checked at commit, not per statement: Hibernate flushes inserts before
    -- deletes, so removing a record and adding it again in one transaction inserts
    -- the new line while the old one still exists. The duplicate is still rejected
    -- if it survives to the end of the transaction.
    -- https://www.postgresql.org/docs/18/sql-set-constraints.html
    CONSTRAINT cart_line_one_per_record UNIQUE (cart_id, record_id) DEFERRABLE INITIALLY DEFERRED
);
