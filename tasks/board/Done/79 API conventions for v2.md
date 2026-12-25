## Review report (round 1, 2026-12-25): APPROVED

Reviewed at `1d00824` (PR #136). No blocking findings.

### Checked

- **Amounts:** recalculated with an own script in whole cents, `HALF_EVEN`. The seven rows of the table (also the column before rounding) and both example carts are right, and so is the 20.00 to 40.00 scenario of #133. The table has all the rows of the story, plus the one of the example cart.
- **Stories #131 to #133 and "Questions of Phase 4":** every scenario that concerns the API has a rule, and none says something else. The only exception to "however large" (one `quantity` above 2147483647 is a 400) is written, and the owner accepted it.
- **Sections 1 to 9 and the code of today:** the names, the money pattern, `null` for a missing value, the 404 of a repeated `DELETE` and `no-store` still hold. In `CartService` the sum that does not fit is a 400 today, as the text says. `format` is an enum `@RequestParam`, so `sort` can work and fail in the same way. The sentences that v2 makes false are left to cards 81, 83 and 86, and section 10 says so.
- **RFC 9110:** read sections 9.3.4 (201 when a `PUT` creates, 200 or 204 when it changes) and 15.5.10 (conflict with the current state that the user may solve). The ADR describes both correctly.
- **ADR 0011:** follows the format of the others, is in the index, and has the alternatives with their reasons. Its trial of the pact and of the object member was not repeated; Task 86 has a criterion for it.
- **Approval:** the answer of the owner is in this card.
- **Skills record of the worker:** present, with evidence for the three skills.
- **Scope:** only the owned paths change. No secrets.
- **Tests:** only documents change, so no suite was run locally. `traceability-check.mjs` passes: 201 references in 45 scenarios. The merge waits for `pr-gate`.

### Notes (no action needed)

- FYI: the description of the PR still says "do not merge yet". It was written before the owner's answer, which is in this card. The squash commit does not use that text.

**Skills invoked:** `api-and-interface-design`, `documentation-and-adrs`; `code-review-and-quality` (preloaded).

---

# Task 79: API conventions for v2

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:api] [tag:S]

**Description:** Pact and the OpenAPI baseline freeze the rules of the API, so the ones that v2 needs are agreed before any endpoint changes: how to ask for an order, what the API answers when there is not enough stock, and how a cart shows a discount.

**Acceptance criteria:**
- [x] `docs/api-conventions.md` describes the `sort` parameter: its values, its default, what an unknown or empty value does, and that every order ends with the record id.
- [x] It describes the answer when a cart would hold more copies than the stock, with its status and its `detail`. If the status is new (409), the table of status codes has it.
- [x] It describes how a discount code is applied and removed, what the cart shows with it, and how it is rounded.
- [x] An ADR records the choices that had a real alternative. The owner has approved the text.

**Verification:**
- [x] The examples in the document agree with each other: every amount is recalculated by hand.
- [x] `pr-gate` is green.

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

## Owner question (round 1, 2026-12-25): approve the rules of v2

The rules are written in section 10 of [`docs/api-conventions.md`](../../../docs/api-conventions.md#10-rules-of-v2), and the reasons in [ADR 0011](../../../docs/adr/0011-sort-stock-and-discounts-in-the-api.md). They follow the approved stories (#131, #132, #133) and your answers of Phase 4. **Do you approve them, with the recommended option in each row?**

| # | What to decide | Options | Recommended, and why |
|---|---|---|---|
| 1 | Names of the five orders in the API and in the address | a) `PRICE_ASC`, `PRICE_DESC`, `YEAR_ASC`, `YEAR_DESC`, `NEWEST`. b) The same in lower case, `price-asc` | **a.** The formats are already in capital letters (`LP`), so there is one style |
| 2 | What the shopper reads when there are not enough copies | a) `Only 3 copies of "Kind of Blue" are in stock.` b) The same with "record 42" | **a.** The page shows this text, and nobody knows a record by its number. With no copies: `"Kind of Blue" is sold out.` |
| 3 | Does the error also have the number of copies as separate data? | a) No, only in the text. b) Yes, in a new field | **a.** Nothing uses it, and it can be added later |
| 4 | A cart holds 5 copies, there are 3, and the shopper sends 5 again | a) Accepted, nothing changes. b) Refused | **a.** Your answer was "not raised", and this does not raise it |
| 5 | A single request for more than 2147483647 copies | a) 400, as today: the number cannot be read. b) 409, like any quantity above the stock | **a.** The story says "however large", so this is its only exception. Adding copies until the sum passes that number does give the 409 |
| 6 | How a code is applied and removed | a) `POST` and `DELETE` on `/api/carts/{id}/discount-code`. b) `PUT` instead of `POST` | **a.** With `PUT`, the HTTP standard asks for one status for the first code and another for the next one |
| 7 | How the cart shows the discount | a) Four new fields: `subtotal`, `discount`, `discountCode` and `discountCodeExpired`. b) The code and "expired" together in one object | **a.** I tried b: the generated API description no longer allows a cart without a code |
| 8 | Texts for a refused code | `Discount code NOPE was not found.`, `Discount code SUMMER10 has expired.`, `code must not be empty.` and `The cart has no discount code.` | **These four.** They follow the errors of today, and can change later without breaking anything |

After your yes, the next round changes "Proposed" to "Accepted" in the ADR and its index, updates the first lines of the conventions, and marks 79 in `tasks/plan.md`.

**Answer (owner, 2026-12-25):** yes to the eight rules, also to the exception of row 5.

## Handoff (2026-12-25, round 1)

- **Files:** `docs/api-conventions.md` (section 10, the 409 in the table of status codes, a link at the top), `docs/adr/0011-sort-stock-and-discounts-in-the-api.md`, its line in `docs/adr/README.md`, and this card. `tasks/plan.md` is not changed until the owner approves.
- **Sections 1 to 9 still describe v1.** Section 10 says that its rules are not built yet, and the cards 81, 83 and 86 correct the older sentences.
- **Amounts:** a script with integer arithmetic read the examples from the document and recalculated them: 27 checks, 0 wrong. They include the seven rows of story #133.
- **The new fields do not break the frontend of today:** tried in a temporary worktree, now removed, with the three amounts and the code as an object in every cart. The 14 interactions of the committed pact pass (`:app:contractTest`), and `openapi-diff` says "backward compatible". The flat fields were not tried: Task 86 checks them with the real code.
- **Checks:** `traceability-check.mjs` passes. No code or test changed, so no suite was run on this branch; `pr-gate` runs them on the pull request.

### For the next cards

- **83:** the sum of copies above 2147483647 changes from 400 to 409. The description of the 400 in `docs/openapi.yaml` and its tests change with it.
- **84 and 87:** the page shows the `detail` as it is. A 404 after applying a code can be about the cart or about the code: only reading the cart tells, as in `addItem` of `cart-store.ts`.
- **86:** a code with a null character must be a 404 and not a 500 (Task 67 had the same problem in the search). `discountCodeExpired` is never `true` without a code.

### Skills used

- `api-and-interface-design`: only new members, the same errors and names as today, and the repeated request defined for each new operation.
- `documentation-and-adrs`: ADR 0011 with its alternatives, in the format of the project.
- `source-driven-development`: read RFC 9110 (sections 9.3.3, 9.3.4 and 15.5.10) and the Pact page about matching. The rule of 201 is why `PUT` is not recommended.

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/136

## Handoff (2026-12-25, round 2)

After the answer: ADR 0011 and its index say "Accepted", the first lines of the conventions have the approval, and 79 is marked in `tasks/plan.md`. The rules did not change.
