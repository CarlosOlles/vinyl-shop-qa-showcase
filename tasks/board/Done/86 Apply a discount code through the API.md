# Task 86: Apply a discount code through the API

**Priority:** HIGH

[tag:phase-4] [tag:backend] [tag:api] [tag:M]

**Issue:** #133

**Description:** Endpoints to apply and to remove the code of a cart. Every answer of the cart shows the subtotal, the discount and the total.

**Acceptance criteria:**
- [x] Applying a valid code, replacing it with another and removing it answer with the whole cart.
- [x] An unknown (404), an expired (409) or an empty code (400) is refused with Problem Details and leaves the cart as it was. Removing a code that is not there is a 404.
- [x] Capital letters and surrounding spaces in a code do not matter. An empty cart can have a code, and keeps it when its last line is removed.
- [x] A code that expires while it is in a cart stops lowering the total, and the answer says so.
- [x] The new members of the cart do not break the frontend of today: its pact passes before it is regenerated.
- [x] An API regression test applies a code, changes quantities, and checks the three amounts.

**Verification:**
- [x] `./gradlew build` and `./gradlew contractTest` pass, and `apiRegressionTest` passes against the stack.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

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

## Handoff (round 1, 2026-12-25)

### What was done

- `POST` and `DELETE /api/carts/{id}/discount-code`, as in section 10 of the conventions. Both answer with the whole cart.
- Every cart answer has `subtotal`, `discountCode`, `discountCodeExpired`, `discount` and `total`. `CartController` reads the clock once per answer, so all the amounts are from the same moment.
- `CartService` takes the lock of the cart, then looks for the code, and refuses an expired one with the new `DiscountCodeExpiredException` (409).
- `Cart`: `removeDiscountCode()` and `isDiscountCodeExpired(now)`. `getTotal()` without a moment is deleted.
- `docs/openapi.yaml` is regenerated. No file in `frontend/` changes.

### Decisions

- The code is normalised in the request body (`ApplyDiscountCodeRequest`, with `DiscountCode.normalise`), not in the service as the handoff of 85 suggested. So "empty" is decided after the spaces are gone, in one place. A caller of the service with another text only gets a 404.
- Tabs, line breaks and non-breaking spaces count as spaces, as in the search. The conventions say so now.
- A code with a null character is a 404 without a query: PostgreSQL refuses the query, and it was a 500 before the guard (seen in the test).
- `{"code": 123}` is read as the text `123`, so it is a 404 and not a 400. Jackson converts it; the conventions do not mention this case.

### Checks

- `./gradlew build`: passes. `:app:test` 512, contract 17, `openApiDiff` 8, export 1: 0 failed, 0 skipped.
- The committed pact passed with `:app:contractTest` before any regeneration. `./gradlew contractTest` passes and leaves `frontend/pacts/` without differences.
- Against my own stack (project `t86`, removed afterwards): `apiRegressionTest` 44 of 44, `apiSmokeTest` passes, and the 23 Playwright tests pass with the frontend of today.
- `:app:pitest`: 109 of 115 mutants killed (95%). The other six are the same getters as in 85. `jacocoTestCoverageVerification` passes.
- `traceability-check.mjs` passes. `pr-gate` is checked on the pull request.
- Seen failing first: the domain and service tests did not compile without the new code, and the controller and spec tests failed without the endpoints. The two API tests were written after the endpoints, so they were not seen failing.

### Changed tests that already existed

- `CartTest`, `CartRepositoryTest` and `CartServiceIntegrationTest` use `getTotal(NOW)`. In `CartRepositoryTest` one total goes from 39.90 to 34.90, because that cart has a code of 5.00.
- `OpenApiValidationTest` failed: its example cart was the one of v1, without the new required members. Each broken cart now comes from one valid cart with one change. Without that, "missing member" would have passed because of the other missing members.

### Documentation

- `docs/api-conventions.md`: sections 4, 7, 8 and 10. `docs/traceability.md`: story #133, without "The cart page" (Task 87). `app/README.md`: the table of migrations. `tasks/plan.md`: 85 and 86.

### For Task 87

- The summary row of #133 in `docs/traceability.md` has 9 scenarios; "The cart page" is the tenth. Contract and UI are 0 until then.

### Skills used

- `api-and-interface-design`: the contract of section 10 first, only new members in the answer, and one place for the validation.
- `test-driven-development`: tests before the code in the domain, the service and the controller.
- `incremental-implementation`: domain, service, endpoints, then API tests and docs, each one green before the next.
- `source-driven-development`: `@TestBean` (Spring) and `@NotEmpty` (Bean Validation 3.1) checked in their official pages. The Hibernate Validator guide could not be opened (HTTP 526), so `@NotBlank` was checked in its class file.
- `debugging-and-error-recovery`: the failure of `OpenApiValidationTest`.
- Not used: `security-and-hardening`. The new input is one text, used in a query with parameters.

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/143

## Review report (round 1, 2026-12-25): APPROVED

Reviewed at `64ecced`, up to date with `main` (`3ecec55`). No blocking findings.

### Acceptance criteria

- **Apply, replace, remove; refusals:** correct, and a refused code leaves the committed cart as it was. I also saw the 200, 400, 404 and 409 answers on the packaged jar with a real PostgreSQL.
- **Typing, empty cart, expiry inside the cart:** correct. The three amounts and the expired flag use one reading of the clock.
- **Frontend of today:** `frontend/` and the migrations do not change. The committed pact passes when it is run again without regenerating it, and `contractTest` leaves no difference.
- **API regression test:** present, and it can fail (below).

### Open points of the handoff

- **Normalising in the request body:** accepted. "Empty" is decided after the spaces are gone, in one place, and the service documents what it expects.
- **`OpenApiValidationTest`:** no assertion is weaker. The same five cases expect the same five rules, and each one now differs from a valid cart in one thing only.
- **`{"code": 123}` is a 404:** accepted. Section 7 gives a 400 to a body that cannot be converted, and this one can (`true` too). An array or an object is a 400. The cart does not change.
- **The two API tests, never seen failing:** they can fail. I built four broken jars in a separate clone and ran `CartApiTest` against each:

| Fault | Test that fails |
|---|---|
| No capital letters when normalising | `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| Discount that ignores the quantity | `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| Removing a missing code answers 200 | `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| No check of the last day | `refusesAnExpiredDiscountCodeAndKeepsTheOneOfTheCart` |

`CartControllerTest` also fails when the expired flag is always `false`, when the controller ignores the injected clock, and when the request is not normalised. PIT does not cover those classes.

### Findings (none blocks)

1. **Optional:** `docs/openapi.yaml` gives `"6.0"` as the example of `discount`, although `CartDto` says `6.00`. It breaks the pattern of the same member (two decimals). The generator drops the last zero, so an example that does not end in 0 avoids it.
2. **Consider:** a code has no maximum length. A code of 1.5 MB gets a 404 that repeats all of it. The column holds 50 characters. A limit would be a new rule of the contract, so it is not for this task.
3. **Nit:** some Javadoc lines were not wrapped again (`CartService`, `CartServiceTest`, `CartServiceIntegrationTest`), and `CartService` has a blank line in the middle of its fields.

### Checks run

- `./gradlew build`: passes. `:app:test` 512, contract 17, `openApiDiff` 8, export 1; 0 failed, 0 skipped. Only `:app:test` and `openApiCheck` ran again; the rest was up to date. The provider verification was then forced.
- `./gradlew contractTest :app:pitest`: passes, 109 of 115 mutants killed.
- `apiRegressionTest`: 44 of 44, against the packaged jar and my own PostgreSQL container (removed afterwards), not the Compose stack.
- `traceability-check.mjs`: passes. `pr-gate` was green on `64ecced`.
- Not run by me: the full Playwright suite. `pr-gate` ran `@smoke`.

### Security, documentation and skills

- The code goes to the query as a parameter, errors show nothing internal, and there are no secrets in the diff.
- The conventions, the traceability matrix and `app/README.md` match the code, except finding 1.
- The skill record of the worker is complete and has evidence.
- Skills used in the review: `code-review-and-quality` (preloaded), `security-and-hardening`, `test-driven-development`, `api-and-interface-design`.
