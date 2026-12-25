# Task 85: Discount codes: schema and rules

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:database] [tag:M]

**Issue:** #133

**Description:** A cart can have one discount code: a percentage or a fixed amount, with an expiry date. This card adds the table, the codes of the seed and the rules in `domain`. Nothing is visible in the API yet.

**Acceptance criteria:**
- [ ] A migration creates the codes with named constraints and adds the code to the cart. The seed has one code for each case that the tests need, also an expired one.
- [ ] The discount is calculated from the subtotal on every read and is never stored, so changing a quantity cannot apply it twice.
- [ ] The total never goes below 0.00, and percentages are rounded as `docs/api-conventions.md` says.
- [ ] The last valid day in Madrid time, the day after it, and a fixed amount equal to and above the subtotal each have a unit test. The date comes from a clock that the tests control.

**Verification:**
- [ ] `./gradlew build` passes.
- [ ] `./gradlew :app:pitest` stays at or above its threshold, and the card explains every surviving mutant of the new classes.
- [ ] `pr-gate` is green.

**Dependencies:** C8

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/resources/db/migration/V5__….sql` (the next free number when it is rebased)
- `Cart.java`, a new `DiscountCode.java`, its repository, and their tests

**Estimated scope:** M

**Notes:**
- The seed codes are test data in a public repository, not secrets.
- No code of the seed may expire by itself: use a date far in the past or far in the future.
