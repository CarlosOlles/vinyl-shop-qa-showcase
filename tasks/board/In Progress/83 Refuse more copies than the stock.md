# Task 83: Refuse more copies than the stock

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Issue:** #132

**Description:** A cart cannot hold more copies of a record than the shop has. The rule covers adding a record and changing a quantity. Stock is not reserved: two carts can hold the last copy until v3 has orders.

**Acceptance criteria:**
- [ ] Adding or changing to more copies than the stock is refused, says how many there are, and leaves the cart as it was. Exactly the stock is accepted, and stock 0 accepts none.
- [ ] Adding counts the copies that are already in the cart.
- [ ] A cart that already holds more than the stock can still be read, lowered and emptied, but not raised.
- [ ] Every quantity above the stock gets the same 409, however large. Today, copies that do not fit an `int` together with the ones in the cart get a 400.
- [ ] Carts do not reserve copies: two carts can hold the last one.
- [ ] Simultaneous adds to one cart cannot pass the limit.
- [ ] Tests that hold more copies than the stock change because the requirement changed. The card lists each one with its reason, and none is deleted or weakened.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` and every Playwright test passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 79

**Parent:** None

**Children:** None

**Files likely touched:**
- `Cart.java`, `CartService.java`, `GlobalExceptionHandler.java` and an exception
- Their tests, `CartApiTest.java`
- `e2e/tests/seeded-cart.spec.ts`, `e2e/tests/cart.spec.ts` (their data)
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- Known conflicts today: `seeded-cart.spec.ts` puts 2 copies of "Blue Train" (stock 1) in a cart, `cart.spec.ts` puts 2 of "Saxophone Colossus" (stock 0), and `CartServiceTest` has `addItemAcceptsARecordWithStock0`.
- Change the data of the tests, not the seed: `CatalogueSeedDataTest` guards the stock 0 and stock 1 rows.
