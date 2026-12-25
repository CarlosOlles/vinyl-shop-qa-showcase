# Task 85: Discount codes: schema and rules

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:database] [tag:M]

**Issue:** #133

**Description:** A cart can have one discount code: a percentage or a fixed amount, with an expiry date. This card adds the table, the codes of the seed and the rules in `domain`. Nothing is visible in the API yet.

**Acceptance criteria:**
- [x] A migration creates the codes with named constraints and adds the code to the cart. The seed has one code for each case that the tests need, also an expired one.
- [x] The discount is calculated from the subtotal on every read and is never stored, so changing a quantity cannot apply it twice.
- [x] The total never goes below 0.00, and percentages are rounded as `docs/api-conventions.md` says.
- [x] The last valid day in Madrid time, the day after it, and a fixed amount equal to and above the subtotal each have a unit test. The date comes from a clock that the tests control.

**Verification:**
- [x] `./gradlew build` passes.
- [x] `./gradlew :app:pitest` stays at or above its threshold, and the card explains every surviving mutant of the new classes.
- [x] `pr-gate` is green (the reviewer checks it before the merge).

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

## Handoff (round 1, 2026-12-25)

### What was done

- `V5__create_discount_code.sql`: the table `discount_code`, with five named constraints besides its primary key, and the nullable column `cart.discount_code_id` with its foreign key. A code that a cart has cannot be deleted.
- `DiscountCode`: a percentage or a fixed amount, and whether the last day is over in `Europe/Madrid`.
- `Cart`: `getSubtotal()`, `getDiscountCode()`, `applyDiscountCode(code)`, `getDiscount(now)` and `getTotal(now)`. Only the code is stored; the amounts are calculated on every read.
- `CartRepository`: both reads of a cart also load its code, still in one query.
- `ClockConfiguration`: a `Clock` bean in UTC. Nothing uses it until Task 86.

| Seed code | Takes off | Last day | Why |
|---|---|---|---|
| `VINYL10` | 10% | 2999-12-31 | The normal case, and the example of the conventions |
| `VINYL15` | 15% | 2999-12-31 | Halves of a cent with real prices (24.90 and 22.50) |
| `WELCOME5` | 5.00 | 2999-12-31 | Below every price (the cheapest record is 9.90) |
| `GIFT20` | 20.00 | 2999-12-31 | Above the cheapest records, for a total of 0.00 |
| `SUMMER10` | 10% | 2020-08-31 | Expired |

### Decisions

- The amounts take an `Instant`, not the clock. The caller reads the clock once and uses that moment for every amount, so midnight cannot fall between the discount and the total.
- `getTotal()` without a moment is still the total of v1, because `CartDto` uses it and the API must not change here.
- No validation in the factories of `DiscountCode`: the rules on the data are constraints, as in `Record`.

### Checks

- `./gradlew build`: passes, 494 tests in `app`, 0 failed, 0 skipped. The OpenAPI baseline and the pact are unchanged.
- `:app:pitest`: 94 of 100 mutants killed (94%, threshold 80%). `DiscountCode`: 8 of 8. `Cart`: 35 of 36. The six others are getters that no unit test calls, as before this card: `Cart.getId` and five of `Record`. No mutant of the new code survives.
- `:app:jacocoTestCoverageVerification` and `traceability-check.mjs` pass.
- After these runs, only the line breaks of one comment in `CartRepository` changed.
- Seen failing first: the domain tests did not compile without the new methods. The two tests about loading the code of a cart failed until the query fetched it. The tests of the table were written after the migration, so they were not seen failing.

### Documentation

- `docs/traceability.md` is unchanged: no scenario of #133 works for a shopper yet. Task 86 adds the story, and can list `DiscountCodeTest`, `CartTest` (`Discount`) and `DiscountCodeRepositoryTest`.
- Section 10 of the conventions still says "Not built yet: Tasks 85 and 86", which is right until 86.

### For Task 86

- `CartDto` must use `getSubtotal()`, `getDiscount(now)` and `getTotal(now)` with one `now` from the `Clock` bean. Then delete `getTotal()`: it ignores the discount.
- `applyDiscountCode` accepts an expired code: the service has to refuse it (409). It also has to put the typed code in capital letters and without spaces before `findByCode`, and to add the removal of a code.
- Seen, not touched: the table of migrations in `app/README.md` stops at V4 and calls it "reserved".

### Skills used

- `test-driven-development`: `DiscountCodeTest` and the `Discount` cases of `CartTest` before the domain code.
- `incremental-implementation`: first the rules, then the table and the queries, each one with its tests green.
- `source-driven-development`: `num_nonnulls` (PostgreSQL 18) and `Clock` (Java 25) checked in their official pages. The Hibernate guide could not be opened (HTTP 526); the fetch join copies the one already in the query, and a test counts the statements.
- Not used: `api-and-interface-design` (the API does not change) and `security-and-hardening` (no input from outside yet).

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/142

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer, on 1fe4d1a (`main` at 878cf54 is its base):

- `./gradlew build :app:pitest :app:jacocoTestCoverageVerification`: passes. `:app:test` run again without the cache: 468 of 468, 0 skipped. With the 17 contract tests, 8 of `openApiDiff` and the export, that is the 494 of the handoff.
- PIT: 94 of 100. The six others are the getters that the handoff names, and none is in the new code.
- Four things broken on purpose, one at a time: the code not fetched with the cart (2 tests fail), the last day in UTC (2), a fixed amount without its limit (4) and `HALF_UP` (1).
- The rules match section 10 of the conventions: rounding, limit, last day in Madrid, and an expired code that stays in the cart.
- `num_nonnulls` checked in the PostgreSQL 18 page. The API, `docs/openapi.yaml` and the pact do not change.
- `traceability-check.mjs` passes. `pr-gate` was green on 1fe4d1a.

**The two points of the dispatch:**

- `CartRepository` is justified. Without the fetch, the code of a cart is loaded with one more query, or fails when it is read after the transaction. It is one more join to a single row, so the number of queries and of rows does not grow.
- `getTotal()` without a moment is safe until 86. Only `CartDto` uses it, and nothing in the application can give a cart a code yet, so both totals are the same. Its comment says who removes it. Task 86 must delete it, not only stop using it.

**Worker's skill record:** complete, with evidence for each skill. The tests of the table were written after the migration, and the handoff says so.

**Seen, not of this card:** the table of migrations in `app/README.md` stops at V4 and says "reserved". It was already out of date, and Task 86 can correct it.

**Skills used in the review:** `code-review-and-quality`, `test-driven-development`, `source-driven-development`, `performance-optimization`.
