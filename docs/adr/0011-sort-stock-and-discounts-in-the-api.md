# ADR 0011: One `sort` value, 409 for a refused change, and flat discount members

- **Status:** Proposed (waits for the owner, Task 79)
- **Date:** 2026-12-25
- **Related:** [ADR 0004](0004-pact-in-addition-to-openapi-checks.md), [ADR 0008](0008-api-conventions.md), [API conventions, section 10](../api-conventions.md#10-rules-of-v2), stories #131, #132 and #133, Tasks 79, 81 to 87

## Context

v2 adds sorting, stock control and discount codes. The owner has already decided what the shop does (the three stories and the questions of Phase 4 in [`tasks/plan.md`](../../tasks/plan.md#questions-of-phase-4)). This record is about how the API says it. The Pact contracts and the OpenAPI baseline freeze these names, so they are chosen before the first endpoint changes.

Two limits apply. The frontend of v1 must keep working while the API gets ahead of it, and [ADR 0008](0008-api-conventions.md) stays as it is: Problem Details without extra members, and money as strings.

## Decision

1. **One parameter, `sort`, with five values:** `PRICE_ASC`, `PRICE_DESC`, `YEAR_ASC`, `YEAR_DESC` and `NEWEST`. They are upper case, like the values of `format`. The default order has no value of its own.
2. **A change that the shop refuses because of its state is a 409.** This covers too few copies and an expired code. The `detail` gives the reason, with the title of the record and the number of copies. There is no extra member with the number.
3. **`POST` and `DELETE` on `/api/carts/{id}/discount-code`.** The name is singular, because a cart has one code at most. Both answer `200` with the whole cart.
4. **The cart gets four flat members:** `subtotal`, `discount`, `discountCode` (a string or `null`) and `discountCodeExpired` (a boolean). `total` keeps its name and is what the shopper pays.

The details are in the [API conventions, section 10](../api-conventions.md#10-rules-of-v2).

## Alternatives considered

- **Two parameters, `sort=price&order=desc`.** It allows combinations that mean nothing, such as "newest, descending", and each one would need a rule.
- **Spring Data's `sort=price,desc`.** It lets a client sort by any field, also by those whose order depends on the database (artist, title), and it ties the API to Spring Data.
- **`price-asc` in lower case.** It looks better in the address, but the API would have two styles for fixed sets of values, and the default conversion of Spring would not read it.
- **400 or 422 for too few copies.** The request is correct, and the same one works on another day. [RFC 9110, section 15.5.10](https://www.rfc-editor.org/rfc/rfc9110#section-15.5.10) describes 409 as a conflict with the current state that the user may be able to solve.
- **An extra member with the number of copies, such as `availableStock`.** No client needs it: the page shows the `detail`, and the record already has its `stock`. It can be added later without breaking anything.
- **`PUT` for the code.** It says "replace" better. But a `PUT` that creates something must answer 201 ([RFC 9110, section 9.3.4](https://www.rfc-editor.org/rfc/rfc9110#section-9.3.4)), so the first code would answer 201 and the next one 200. In this API, `PUT` only changes what already exists: on a record that is not in the cart it is a 404.
- **An object, `"discountCode": {"code": "VINYL10", "expired": false}`.** It keeps the two values together. It was tried on the code of v1: the generated OpenAPI 3.0 spec lost the "may be `null`" of an object, so a cart without a code would not match its own spec. Getting around it needs special code for one member.
- **Keeping `total` as the sum before the discount, and adding `amountDue`.** Nothing would change its meaning, but a page that shows `total` would show the wrong price to pay.

## Consequences

- The frontend of v1 keeps working. In a trial, the API answered with the three amounts and a code (as an object): the 14 interactions of the committed pact passed, and `openapi-diff` called the change backward compatible. Pact ignores members of an answer that it does not expect ([matching](https://docs.pact.io/getting_started/matching)).
- The meaning of `total` changes for a cart with a code. Only the new frontend can apply one, so no old page shows a total that it cannot explain.
- `discountCodeExpired` is `false` in a cart without a code. The type allows `true` with `null`, so a test must check that it never happens (Task 86).
- `POST` does not say by itself that repeating it is safe. For a code it is, and the conventions say so.
- 409 has two reasons, but never on the same path, so a client always knows which one it is.
