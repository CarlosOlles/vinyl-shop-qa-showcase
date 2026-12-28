# Task 117: Shipping costs and the amounts of an order

**Priority:** HIGH

[tag:phase-5] [tag:backend] [tag:S]

**Issue:** #168

**Description:** The rules of the money of an order, without endpoints: the price of the shipping for each country, the total, and the part of it that is VAT.

**Acceptance criteria:**
- [ ] Each country of the agreed list has its price, and no other country is accepted.
- [ ] The total is the subtotal, minus the discount, plus the shipping. The discount never lowers the shipping, also when it takes off the whole subtotal.
- [ ] The VAT included in the total is calculated and rounded once, as the conventions say.
- [ ] Unit tests cover each rule, with at least one amount that would come out wrong with floating-point numbers.

**Verification:**
- [ ] `./gradlew build` passes.
- [ ] `./gradlew :app:pitest` stays at or above its threshold.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** C11

**Parent:** None

**Children:** None

**Files likely touched:**
- Two or three classes in `domain`, and their tests
- `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- `BigDecimal` from end to end, like the cart.
- The prices can live in the code, like the formats: nobody can edit them in v3.
