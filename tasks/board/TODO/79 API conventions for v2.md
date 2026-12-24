# Task 79: API conventions for v2

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:api] [tag:S]

**Description:** Pact and the OpenAPI baseline freeze the rules of the API, so the ones that v2 needs are agreed before any endpoint changes: how to ask for an order, what the API answers when there is not enough stock, and how a cart shows a discount.

**Acceptance criteria:**
- [ ] `docs/api-conventions.md` describes the `sort` parameter: its values, its default, what an unknown or empty value does, and that every order ends with the record id.
- [ ] It describes the answer when a cart would hold more copies than the stock, with its status and its `detail`. If the status is new (409), the table of status codes has it.
- [ ] It describes how a discount code is applied and removed, what the cart shows with it, and how it is rounded.
- [ ] An ADR records the choices that had a real alternative. The owner has approved the text.

**Verification:**
- [ ] The examples in the document agree with each other: every amount is recalculated by hand.
- [ ] `pr-gate` is green.

**Dependencies:** 78

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/api-conventions.md`
- `docs/adr/` (one new ADR and its row in the index)

**Estimated scope:** S

**Notes:**
- Sentences such as "sorting is v2" and "stock is not checked in v1" are corrected by the cards that change the behaviour, not here.
- Stops with `NEEDS-OWNER`: changing these rules needs the owner's approval (that document, first paragraph).
