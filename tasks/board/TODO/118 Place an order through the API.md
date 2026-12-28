# Task 118: Place an order through the API

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:api] [tag:M]

**Issue:** #168

**Description:** A customer turns their cart into an order. The order, the stock and the cart change together or not at all.

**Acceptance criteria:**
- [ ] An order takes its copies from the stock, empties the cart, uses up its discount code, and keeps the artists, titles, prices, address and amounts of that moment. A later change of a record does not alter it.
- [ ] It is refused, and nothing changes, when there is no login, the cart is empty, a record has too few copies, or the total is not the one that the shopper saw (a price changed or a code expired). Each case has the status and the `detail` of the conventions.
- [ ] Two customers who buy the last copy at once get one order and one refusal. The same request sent twice gives one order.
- [ ] The API gives the amounts for a country before the order is placed.
- [ ] An API regression test buys and then finds the lower stock in the catalogue.
- [ ] A country that is not in the list, or an address with a missing field, is a 400 that names the field.
- [ ] The total decides, not each price: if two prices change and the total is the same, the order is placed.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] The API and browser suites pass twice in a row on the same stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 117

**Parent:** None

**Children:** None

**Files likely touched:**
- A Flyway migration (the next free number)
- The order in `domain`, its repository, service and controller, and their tests
- A new API test class
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- Lock the records in the order of their id, or two orders with the same records can block each other.
- From now on tests use up the stock of a stack that all of them share, and nothing puts it back. Choose records with enough copies that no other test counts, write which ones in the class header, and say in `CLAUDE.md` how to reset the stack.
- `order` is a reserved word in SQL.
- If it does not fit in one session, the amounts for a country can be a card of their own.
