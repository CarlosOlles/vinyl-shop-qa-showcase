# Task 110: API conventions for v3

**Priority:** HIGH

[tag:phase-5] [tag:docs] [tag:api] [tag:security] [tag:M]

**Description:** Pact and the OpenAPI baseline freeze the rules of the API, so the ones that v3 needs are agreed before any endpoint changes: how a customer is recognised, who may see a cart or an order, and what an order contains.

**Acceptance criteria:**
- [ ] `docs/api-conventions.md` has the rules of accounts: paths, the cookie and its attributes, how long it lasts, 401 and 403 with their `detail`, and the same answer for an unknown email and a wrong password.
- [ ] It says who may use a cart that belongs to a customer, how two carts are joined at login, and that somebody else's cart or order is a 404.
- [ ] It has the rules of an order: its amounts and their rounding, the price of the shipping, what the shopper sent as the expected total, and every reason to refuse it. It also has the rules of the wishlist.
- [ ] An ADR records why the login is a JWT in a cookie that scripts cannot read, with its alternatives and limits. The owner has approved the text.

**Verification:**
- [ ] The examples agree with each other: every amount is recalculated by hand.
- [ ] `pr-gate` is green.

**Dependencies:** 109

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/api-conventions.md`
- `docs/adr/` (a new ADR and its row in the index)

**Estimated scope:** M

**Notes:**
- Stops with `NEEDS-OWNER`: changing these rules needs the owner's approval (that document, first paragraph).
- The frontend never calculates a total (section 4), so the checkout page needs the amounts for a country from the API before the order is placed.
- Requests that change something travel with the cookie, so the ADR has to explain the protection against CSRF.
- Sentences such as "401, 403: not used in v1" are corrected by the cards that change the behaviour.
