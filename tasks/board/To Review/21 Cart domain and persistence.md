# Task 21: Cart domain and persistence

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:backend] [tag:M]

**Description:** Anonymous server-side cart (identified by a random UUID the frontend keeps in localStorage) with lines and a `BigDecimal` total. Business rules are test-driven at unit level.

**Acceptance criteria:**
- [ ] Migration `V4__create_cart.sql` with cart (UUID primary key, generated server-side, not guessable) and cart-line tables; entities and repository.
- [ ] Domain rules: adding an existing record increments quantity instead of adding a line; quantity ≥ 1; total = Σ price × quantity with `BigDecimal` and HALF_EVEN rounding to 2 decimals. Stock is not checked in v1 (stock control is v2).
- [ ] Unit tests for every rule (written first); `@DataJpaTest` for persistence.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

**Dependencies:** 16, C3

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/resources/db/migration/V4__create_cart.sql`
- `app/src/main/java/.../domain/Cart.java`, `CartLine.java`
- `app/src/main/java/.../repository/CartRepository.java`
- `app/src/test/java/.../domain/CartTest.java`
- `app/src/test/java/.../repository/CartRepositoryTest.java`

**Estimated scope:** Medium
