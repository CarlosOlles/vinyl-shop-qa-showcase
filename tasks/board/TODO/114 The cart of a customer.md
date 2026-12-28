# Task 114: The cart of a customer

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:api] [tag:security] [tag:M]

**Issue:** #167

**Description:** An anonymous cart becomes the cart of the customer who logs in, and is joined with the one they already had. From then on only that customer can use it.

**Acceptance criteria:**
- [ ] After logging in, the customer gets one cart with the records of both. A record that was in both has the sum of its copies, limited by the stock as the conventions say.
- [ ] The discount code after joining is the one that the conventions say. The anonymous cart no longer exists.
- [ ] Joining the same cart twice, or from two tabs at once, does not duplicate copies.
- [ ] The cart of a customer is a 404 for anybody else, with or without an account, on every cart endpoint. Anonymous carts work as before.
- [ ] Signing up with a cart in the browser makes it the cart of the new account.
- [ ] Logging in with the id of another customer's cart changes neither cart and shows none of its records.
- [ ] A record that was above its stock before joining keeps its copies and gets no more. An expired code of the account gives way to a valid one of the browser.

**Verification:**
- [ ] `./gradlew build` passes, and `apiRegressionTest` passes against the stack.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 113

**Parent:** None

**Children:** None

**Files likely touched:**
- `V7__add_cart_owner.sql`
- `Cart.java`, `CartService.java`, `CartRepository.java`, `CartController.java`, and their tests
- `CartApiTest.java`
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- Two carts are locked here. Always lock them in the same order, or two requests can wait for each other for ever.
- `Cart` does not let a line pass the stock, unless it already had as many (Task 83). The join has to respect both cases.
