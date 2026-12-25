# Task 86: Apply a discount code through the API

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Description:** Endpoints to apply and to remove the code of a cart. Every answer of the cart shows the subtotal, the discount and the total.

**Acceptance criteria:**
- [ ] Applying a valid code, replacing it with another and removing it answer with the whole cart.
- [ ] An unknown or an expired code is refused with Problem Details and leaves the cart as it was.
- [ ] A code that expires while it is in a cart stops lowering the total, and the answer says so.
- [ ] The new members of the cart do not break the frontend of today: its pact passes before it is regenerated.
- [ ] An API regression test applies a code, changes quantities, and checks the three amounts.

**Verification:**
- [ ] `./gradlew build` and `./gradlew contractTest` pass, and `apiRegressionTest` passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 85

**Parent:** None

**Children:** None

**Files likely touched:**
- `CartController.java`, `CartService.java`, `CartDto.java` and their tests
- `CartApiTest.java`
- `docs/openapi.yaml`, `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The changes of a cart take its lock (`findForUpdate`), and these are changes too.
