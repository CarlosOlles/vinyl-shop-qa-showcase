# Task 83: Refuse more copies than the stock

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Issue:** #132

**Description:** A cart cannot hold more copies of a record than the shop has. The rule covers adding a record and changing a quantity. Stock is not reserved: two carts can hold the last copy until v3 has orders.

**Acceptance criteria:**
- [x] Adding or changing to more copies than the stock is refused, says how many there are, and leaves the cart as it was. Exactly the stock is accepted, and stock 0 accepts none.
- [x] Adding counts the copies that are already in the cart.
- [x] A cart that already holds more than the stock can still be read, lowered and emptied, but not raised.
- [x] Every quantity above the stock gets the same 409, however large. Today, copies that do not fit an `int` together with the ones in the cart get a 400.
- [x] Carts do not reserve copies: two carts can hold the last one.
- [x] Simultaneous adds to one cart cannot pass the limit.
- [x] Tests that hold more copies than the stock change because the requirement changed. The card lists each one with its reason, and none is deleted or weakened.

**Verification:**
- [x] `./gradlew build` passes, and `apiRegressionTest` and every Playwright test passes against the stack.
- [x] `./gradlew :app:pitest` stays at or above its threshold.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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


## Handoff (2026-12-25, round 1)

- **The rule** is in `Cart`: adding counts the copies already in the cart, and changing refuses only a quantity that is higher than both the stock and what the cart holds. `NotEnoughStockException` (in `domain`) has the text of the conventions, and `GlobalExceptionHandler` answers it with a 409. The sum is a `long`, so a quantity that does not fit an `int` gets the same 409.
- **Simultaneous adds:** nothing new was needed. The row lock of Task 22 already makes the second request read the cart after the first one commits. A new test proves it on PostgreSQL, and it fails without the lock.
- **Documents:** `docs/openapi.yaml` (only additions: a 409 on `POST` and `PUT`, and descriptions), sections 7, 8 and 10 of the conventions, `docs/traceability.md` (a table for #132 with six scenarios; Task 84 adds the three about the pages) and the cart rows of `app/README.md`, which said that the stock is not checked.

### Tests that changed because the requirement changed

None was deleted, and the seed is the same.

| Test | Change | Reason |
|---|---|---|
| `CartServiceTest.addItemAcceptsARecordWithStock0` | Now `addItemRefusesARecordWithStock0`: expects the refusal and an empty cart | It protected "stock is not checked in v1", which is no longer true |
| `CartServiceTest.addItemBeyondTheLargestQuantityIsAnInvalidRequest` | Now `addItemBeyondTheLargestQuantityIsRefusedLikeAnyOtherAboveTheStock`; its record has 2147483647 in stock | The sum above an `int` is a 409 and not a 400 |
| `CartTest.incrementBeyondTheLargestQuantityFailsInsteadOfWrappingAround` | Same check with a stock of 2147483647; expects `NotEnoughStockException` | Same reason |
| `CartControllerTest.quantityTheServiceRefusesIsA400` | Now `quantityTheServiceRefusesIsA409`: `POST` and `PUT`, the whole body, quantity 2147483647 | The cart service no longer refuses a quantity with a 400. `GlobalExceptionHandlerTest` still tests that 400 |
| `CartApiDocsTest.operationIsDocumentedWithItsResponses` | Also asks for the 409 on `POST` and `PUT` | It allows only the documented errors |
| `CartApiTest.searchAddAndChangeQuantityUpdatesTheTotal` | "Fuente y caudal" (stock 3) instead of "La leyenda del tiempo" (stock 1) | It puts 3 copies in the cart. The search still goes without the accent |
| `seeded-cart.spec.ts` | 1 of "Blue Train" and 2 of "Kid A", instead of 2 and 1; total €88.90 | "Blue Train" has 1 copy |
| `cart.spec.ts`, label on a phone | "Brilliant Corners" (stock 2) instead of "Saxophone Colossus" (stock 0) | It puts 2 copies in the cart. With the layout from before Task 69 it still fails for both lines |

`cart.spec.ts` also types 5 copies of "Blue Train" in `the error of a failed change stays when a later change succeeds`. That request never reaches the shop, so the test stays as it was.

### Checks

- `./gradlew build`: passes, 411 tests in `app`, 0 skipped. The committed pact passes without changes.
- `:app:pitest`: 76 of 82 mutants killed (93%). The six others are getters without a unit test, as before; none is in the new code. `jacocoTestCoverageVerification` passes.
- Against the stack built from this branch (project `t83`, already removed): `apiRegressionTest` 41 of 41, Playwright 21 of 21. Lint and type check of `e2e/` pass.
- `traceability-check.mjs` passes.

### For the next cards

- **84:** the comment at the top of `frontend/src/components/add-to-cart.ts` still says that sold out records can be added.
- **81:** it also edits section 10 of the conventions, `docs/openapi.yaml` and `docs/traceability.md`. The second of the two to merge runs `./gradlew updateOpenApiBaseline` again.

### Skills used

- `test-driven-development`: the unit, slice and spec tests were written first and 17 cases failed before the rule existed.
- `incremental-implementation`: first the rule with its 409 and documents, then the tests with the database and the running shop.
- `api-and-interface-design`: one error format, no extra member, 400 and 404 before 409.
- `playwright-best-practices`: only the data of two tests changed; the phone test was broken on purpose to see it fail.
- `source-driven-development`: no new library was needed; the lock follows the PostgreSQL and Spring pages already linked in `CartRepository`.
- `story-to-test-cases`: 29 cases from #132. It found the conflict in `CartApiTest`, which this card did not list.
- `write-tests`: wrote the four service tests and the API test, and saw each one fail with the shop broken.

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/138

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer, on b82e676:

- `apiRegressionTest`: 41 of 41, 0 skipped, and Playwright: 21 of 21, against a stack of this branch (project `r83`, removed).
- Three things broken on purpose, in one run: the sum as an `int`, a cart above the stock that cannot be lowered, and a cart read without its lock. 9 of 51 tests of `CartTest` and `CartServiceIntegrationTest` failed, among them the ones written for each rule.
- The eight changed tests: each one follows from the new rule, and none checks less than before.
- Task 81 merged first. The conflicts in `docs/api-conventions.md` and `docs/traceability.md` kept the text of both tasks; after that, `openApiCheck` and `traceability-check.mjs` pass.

Until Task 84, the pages still offer sold out records, and the shop refuses them.
