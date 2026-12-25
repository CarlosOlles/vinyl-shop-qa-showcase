## Review (round 1): APPROVED

Reviewed at `1c3ac46`, on a clean copy of the branch. No blocking findings.

**Acceptance criteria**
- Limit of 50 after normalising: met. On the running stack, a cart with `VINYL10` answered 400 with Problem Details to 51 characters, 404 to 50, and kept its code.
- Tests of 50 and 51 at the lowest layer: met, in the `@WebMvcTest`. That is the lowest layer with both the validation and the Problem Details.
- Examples with two decimals: met. `"5.25"` instead of `"6.00"` was accepted by the orchestrator, and the example cart adds up (3 × 17.49 = 52.47; 10% is 5.25; total 47.22).
- `docs/openapi.yaml` and `docs/api-conventions.md`: met.

**`@CodePointLength` instead of `@Size`:** the right choice. The source of Hibernate Validator 9.1.6 counts code points and accepts null, and PostgreSQL 18 documents that `varchar(n)` counts characters. A `maxLength` in the spec would refuse a code of 50 with spaces around it, which the API accepts. The limit is in the description of `code` and of the 400.

**Can the tests fail?** Each change was made alone and then undone:

| Change | Tests that failed |
|---|---|
| `max = 51` | the two cases of 51 letters |
| `max = 49` | the three cases of 50 |
| `@Size` | the case of 50 emojis |
| example `6.00` | `everyExampleOfAnAmountHasTwoDecimals` |

**Checks run**
- `./gradlew build contractTest`: passed. `:app:test` 519, provider contract 17, `openApiDiff` 8, frontend 258; 0 failed, 0 skipped. `frontend/pacts/` did not change.
- `apiRegressionTest` on its own stack: 44 of 44.
- `pr-gate`: green on `1c3ac46`. No files outside the owned paths, no secrets.

**Notes, no action needed**
- **FYI:** the handoff counts 560 tests in `app`. The reports of this run give 545 without the frontend and the Pact consumer tests. Nothing failed or was skipped.
- **FYI:** the Hibernate link in the code answers 526 for the reviewer too, so its content was checked in the published sources.
- **Optional:** `docs/traceability.md` ("A code that cannot be used") could name the two new tests. The file is outside this task, and its check passes.

**Worker's skill record:** complete, with evidence for each skill.

**Skills used:** code-review-and-quality (preloaded), test-driven-development, security-and-hardening, source-driven-development, api-and-interface-design.

---

# Task 102: Discount code: length limit and API example

**Priority:** MEDIUM

[tag:phase-4] [tag:backend] [tag:api] [tag:XS]

**Issue:** #133

**Description:** Two small findings of the review of Task 86. The API accepts a discount code of any length, although the column holds 50 characters. And `docs/openapi.yaml` shows `"6.0"` as the example of `discount`, which breaks its own pattern of two decimals.

**Acceptance criteria:**
- [x] A code of more than 50 characters, counted after it is normalised, is refused with a 400 and Problem Details, and leaves the cart as it was. A code of exactly 50 characters that does not exist is still a 404.
- [x] Both limits (50 and 51) have a test at the lowest layer that can catch them. Surrounding spaces do not count.
- [x] The example of `discount` in the OpenAPI document has two decimals (`"6.00"`), and so has every other example of an amount. (It is `"5.25"`: see the handoff.)
- [x] `docs/openapi.yaml` and the table of refused codes in `docs/api-conventions.md` describe the limit.

**Verification:**
- [x] `./gradlew build` and `./gradlew contractTest` pass, and `frontend/pacts/` does not change.
- [x] `apiRegressionTest` passes against the stack.
- [x] `pr-gate` is green, and the pull request explains any change that `openApiCheck` calls breaking.

**Dependencies:** 86

**Parent:** None

**Children:** None

**Files likely touched:**
- `ApplyDiscountCodeRequest.java`, `CartDto.java` and the controller tests
- `docs/openapi.yaml`, `docs/api-conventions.md`

**Estimated scope:** XS

**Notes:**
- The owner asked for both fixes on 2026-12-25, before C9.
- The limit is the one of the column (`varchar(50)` in `V5__create_discount_code.sql`), so no migration is needed.

## Handoff (round 1)

**Implementation:** `ApplyDiscountCodeRequest` refuses a normalised code of more than 50 characters. The examples of `CartDto` are a new cart whose amounts do not end in 0.

**Files:** `ApplyDiscountCodeRequest.java`, `CartController.java`, `CartDto.java`, `CartControllerTest.java`, `CartApiDocsTest.java`, `docs/openapi.yaml`, `docs/api-conventions.md`, this card.

**Tests:**
- `./gradlew build contractTest`: passed; `app` 560 tests, 0 failed, 0 skipped. `frontend/pacts/` did not change.
- `./gradlew :api-tests:apiRegressionTest` against its own Compose stack: 44 of 44.
- By hand on that stack: a cart with `VINYL10` kept its code after a code of 51 characters was refused.

**Decisions:**
- `@CodePointLength` (Hibernate Validator), not `@Size`. `@Size` counts an emoji as two characters and PostgreSQL as one, and it would publish a `maxLength` that is wrong for a code with spaces around it. The description of `code` gives the limit.
- **Different from the card:** the example of `discount` is `"5.25"`, not `"6.00"`. swagger-core reads an example as JSON and publishes `6.00` as `"6.0"`; quoting it publishes the quotes. Keeping `"6.00"` needs an `OpenApiCustomizer` bean, in a file outside this task. The orchestrator accepted `"5.25"`.
- `openApiCheck` calls the change backward compatible. A code of more than 50 characters was a 404 and is now a 400.

**Skills used:**
- test-driven-development: the 400 cases and the example test were seen failing before the change. The 404 cases passed from the start: they guard the limit from the other side.
- incremental-implementation: tests, then the fix of each finding, then the OpenAPI baseline, each one run before the next.
- api-and-interface-design: validation at the boundary, with the same Problem Details as the other 400s.
- source-driven-development: the sources of Hibernate Validator 9.1.6 and swagger-core 2.2.48, and the PostgreSQL 18 documentation. The Hibernate documentation site answered with an error (526), so the link in the code was not opened.

**Documentation:** the table of refused codes and a note in `docs/api-conventions.md`; the regenerated `docs/openapi.yaml`.

**Remaining:** nothing. The description of the 400 in `CartController.java` gives the limit too: the orchestrator added that file to the task. After that change, `CartControllerTest`, `CartApiDocsTest` and `openApiCheck` passed again; the other checks ran before it.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/145
