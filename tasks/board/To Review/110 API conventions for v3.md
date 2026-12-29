# Task 110: API conventions for v3

**Priority:** HIGH

[tag:phase-5] [tag:docs] [tag:api] [tag:security] [tag:M]

**Description:** Pact and the OpenAPI baseline freeze the rules of the API, so the ones that v3 needs are agreed before any endpoint changes: how a customer is recognised, who may see a cart or an order, and what an order contains.

**Acceptance criteria:**
- [x] `docs/api-conventions.md` has the rules of accounts: paths, the cookie and its attributes, how long it lasts, 401 and 403 with their `detail`, and the same answer for an unknown email and a wrong password.
- [x] It says who may use a cart that belongs to a customer, how two carts are joined at login, and that somebody else's cart or order is a 404.
- [x] It has the rules of an order: its amounts and their rounding, the price of the shipping, what the shopper sent as the expected total, and every reason to refuse it. It also has the rules of the wishlist.
- [x] An ADR records why the login is a JWT in a cookie that scripts cannot read, with its alternatives and limits. The owner has approved the text.

**Verification:**
- [x] The examples agree with each other: every amount is recalculated by hand.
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

## Owner question (2026-12-28): answered

**Do you approve section 11 of [`docs/api-conventions.md`](../../../docs/api-conventions.md#11-rules-of-v3) and [ADR 0012](../../../docs/adr/0012-login-with-a-jwt-in-a-cookie.md)?** They follow the answers of Phase 5 and the four stories. These points were still open, and the text already has the recommended answer:

| # | Question | Recommended | The other option |
|---|---|---|---|
| 1 | How are passwords stored? | PBKDF2. It accepts every password of 12 to 64 characters | BCrypt, which is better known. It takes 72 bytes, so some passwords with accents or emojis would be refused |
| 2 | What protects against requests from other websites? | `SameSite=Strict`, and a filter that reads `Sec-Fetch-Site`. The clients of today do not change | The CSRF token of Spring Security. The pact, the API tests and the pages have to change, and it skips the check when the token is read by its resolver |
| 3 | What does the second of two identical orders get? | A 409, because the cart is already empty | A key in each request, so that the second one gets the same order. It is safer and needs one more table or column |
| 4 | How is an order numbered? | 1, 2, 3... Only its customer can open it, but the number tells how many orders there are | A random code |
| 5 | Is removing a record twice from the wishlist an error? | No, as story #170 says, although it is a 404 in the cart | None: the story is approved |
| 6 | Both carts hold a record above its stock | The larger of the two quantities stays (4 and 5 with 3 in stock: 5) | The quantity of the account stays |

**Answer of the owner (2026-12-29):** approved, with one change. Point 1 is **BCrypt**, and passwords with accents or emojis are refused. Points 2 to 6 stay as recommended. The rule was written as "printable ASCII only", so the `ñ` and symbols such as `€` are refused too.

The text of story #167 does not name this rule yet. Changing an issue needs the owner's yes.

## Evidence

- Every amount was recalculated with integers of cents: the four orders, the discount, the total after the code expires (64.92), the seven rows of joined copies, and the date of the example in Madrid.
- Spring Security 7.2.1, the version of Spring Boot 4.2.1, was read for ADR 0012: the CSRF check that the resource server skips, the 72 bytes of BCrypt, and the 60 seconds of margin. The advice on CSRF and passwords is from OWASP.
- Not tried, because there is no code yet: that REST Assured, Pact and the browsers send a `Secure` cookie to `http://localhost`. Cards 113 and 115 check it.
- Cards 112, 113, 115, 116 and 120 have what these rules ask of them. 120 also has the subtotal and the code, which the review of Task 109 missed there.

**Skills used:** `api-and-interface-design`, for the paths, the errors and the repeated order; `security-and-hardening`, for the cookie, CSRF, the passwords and the limits.
