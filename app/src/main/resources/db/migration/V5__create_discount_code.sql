-- V5: discount codes (Task 85, issue #133) and the code of a cart. The rules are in
-- docs/api-conventions.md, section 10.
--
-- As in V2 and V4, every rule the data must keep is a named constraint.
-- DiscountCodeRepositoryTest checks each one against a real PostgreSQL (ADR 0001).

CREATE TABLE discount_code (
    id          bigint        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        varchar(50)   NOT NULL,
    -- One of these two says what the code takes off; the other one is NULL.
    percentage  integer,
    amount      numeric(10,2),
    -- The last valid day, included, in the time zone Europe/Madrid. A date and not a
    -- timestamp: the application decides when that day ends.
    last_day    date          NOT NULL,

    CONSTRAINT discount_code_code_unique UNIQUE (code),
    -- The application looks a code up in capital letters and without spaces, so one
    -- stored in another way could never be found.
    CONSTRAINT discount_code_code_format CHECK (code ~ '^[A-Z0-9]+$'),
    -- A CHECK passes when its result is NULL, so these two ignore the empty column.
    CONSTRAINT discount_code_percentage_range CHECK (percentage BETWEEN 1 AND 100),
    CONSTRAINT discount_code_amount_positive  CHECK (amount > 0),
    -- https://www.postgresql.org/docs/18/functions-comparison.html
    CONSTRAINT discount_code_one_kind CHECK (num_nonnulls(percentage, amount) = 1)
);

-- A cart has one code at most, and only the code is stored, never an amount: the
-- discount is calculated from the subtotal on every read.
ALTER TABLE cart
    ADD COLUMN discount_code_id bigint,
    ADD CONSTRAINT cart_discount_code_fk FOREIGN KEY (discount_code_id) REFERENCES discount_code (id);

-- Seed: test data in a public repository, not secrets. Every test layer relies on these
-- rows. No code may expire by itself, so the dates are far in the future or in the past.
INSERT INTO discount_code (code, percentage, amount, last_day) VALUES
    ('VINYL10',  10,   NULL,  '2999-12-31'),
    -- Gives halves of a cent with prices of the catalogue: 24.90 and 22.50.
    ('VINYL15',  15,   NULL,  '2999-12-31'),
    -- Below every price of the catalogue.
    ('WELCOME5', NULL, 5.00,  '2999-12-31'),
    -- Above the cheapest records, so their total is 0.00 and not negative.
    ('GIFT20',   NULL, 20.00, '2999-12-31'),
    -- Expired.
    ('SUMMER10', 10,   NULL,  '2020-08-31');
