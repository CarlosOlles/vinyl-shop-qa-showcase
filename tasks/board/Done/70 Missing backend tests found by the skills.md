# Task 70: Missing backend tests found by the skills

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:api] [tag:S]

**Description:** Three cases that work today and that no test protects at the right layer. From `story-to-test-cases-1`, `story-to-test-cases-5` and `write-tests-5` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [x] Unit: a record with stock 0 can be added to a cart (story #12: stock is not checked in v1).
- [x] Slice (`@WebMvcTest`): `GET /api/records?size=1` is accepted, and the service receives 1 (story #8).
- [x] Service, with committed transactions: adding, changing and removing in one cart leaves another cart with the same record as it was (story #12). Today only a nightly API test catches this.
- [x] Each test was seen failing with the shop broken for a moment, and the card records the change and the message. The code of the shop does not change.
- [x] `docs/traceability.md` has the new tests and the right totals.

**Verification:**
- [ ] `./gradlew :app:test` and `node .github/scripts/traceability-check.mjs` pass, and `pr-gate` is green. (The first two pass locally; `pr-gate` runs on the pull request.)

**Dependencies:** 17, 22, 54

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/.../service/CartServiceTest.java` or `domain/CartTest.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`
- `app/src/test/java/.../service/CartServiceIntegrationTest.java`
- `docs/traceability.md` (stories #8 and #12)

**Estimated scope:** S

**Notes:**
- The cases are accepted, so the skill `write-tests` can write them.
- The case of `size=1` is also the trial of `write-tests` at C7. That trial is thrown away, so the test is still needed here.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/107

**Done:** three tests, and no change in `app/src/main`.
- `CartServiceTest.addItemAcceptsARecordWithStock0` (unit). In the service test and not in `CartTest`, because a stock check could be added to the service or to the domain, and this test runs both.
- `RecordControllerTest.sizeOfOneIsAcceptedAndPassedToTheService` (slice).
- `CartServiceIntegrationTest.changesToOneCartLeaveAnotherCartWithTheSameRecordAsItWas` (service, committed transactions). It checks both carts after each add, change and remove.
- The headers of the three classes name the new risks.

**Seen failing.** `write-tests` broke the shop when it wrote the tests. The worker then made equivalent breaks again, and these are those results. The three classes ran each time (62 tests), and `git checkout` restored the code.

| Test | Break | Message |
|---|---|---|
| Stock 0 | `Cart.add`: `if (record.getStock() < 1) return;` | `Expecting actual: [] to contain exactly (and in same order): [(7L, 1)]` |
| `size=1` | `RecordController`: `@Min(value = 2)` on `size` | `[HTTP status code] expected: 200 but was: 400` |
| Two carts, add | `CartService.addItem` also runs `update CartLine l set l.quantity = :quantity where l.record.id = :recordId` | Line 148: `[("Shared", 1)]` instead of `[("Shared", 2)]` |
| Two carts, change | `CartService.changeQuantity` also runs that `update` | Line 152: `[("Shared", 5)]` instead of `[("Shared", 2)]` |
| Two carts, remove | `CartService.removeItem` also runs `delete from CartLine l where l.record.id = :recordId` | Line 156: `[]` instead of `[("Shared", 2)]` |

The first three breaks ran together. The add break also made two older tests of the class fail (`addingTheSameRecordInASecondRequestRaisesItsQuantity`, `simultaneousAddsOfTheSameNewRecordBothCount`), because it spoils the changed cart too. With the change and remove breaks, only the new test failed.

**Tests:** `./gradlew :app:test --rerun`: 361 of 361, 0 skipped. `traceability-check.mjs` passes. Not run locally: the other suites, PIT and the coverage check.

**Decision for the reviewer:** no scenario of `docs/traceability.md` describes stock 0, `size=1` or two carts, so the tests are in the closest rows. Stock 0 is under "First add creates the cart", `size=1` under "Requested page and size", and the two carts under "First add creates the cart", "Change the quantity" and "Remove a line". Because of the first of those three, the Service total of #12 goes from 5 to 6. No other total changes.

**Documentation:** only `docs/traceability.md`. There is no new command, setting or behaviour.

**Skills used**
- `test-driven-development`: the code already existed, so the failing step was made with the breaks above.
- `write-tests`: wrote the three tests and the rows of `docs/traceability.md`; its diff was read and its breaks repeated.

**Considered and skipped:** `incremental-implementation` (three independent tests, no code of the shop changed).

**Remaining issues:** none.

## Review report (2026-12-24, round 1): APPROVED

Reviewed: PR #107 at 0fa935a, then again after merging `main` (with #105, Task 67) into the branch.

**No blocking findings.** The three tests are at the right layer, each fails for the fault it names, and nothing outside the owned paths changed.

**Breaks repeated by the reviewer** (restored with `git checkout`; run at 0fa935a):

| Break | Result |
|---|---|
| `Cart.add` throws when the stock is lower than the quantity | `addItemAcceptsARecordWithStock0` fails |
| `@Min(value = 2)` on `size` | `sizeOfOneIsAcceptedAndPassedToTheService` fails: expected 200 |
| `addItem` also updates every line of the record | The two-carts test fails at line 148, with two older tests |
| `changeQuantity` also updates every line of the record | Only the two-carts test fails, at line 152 |
| `removeItem` also deletes every line of the record | Only the two-carts test fails, at line 156 |
| `changeQuantity` marks its transaction as rollback-only | The two-carts test fails at line 151, so it reads what was really committed |

**Committed transactions:** the class is not `@Transactional`, each service call commits on its own, and the last break confirms it.

**Checks:** `./gradlew :app:test`: 361 of 361, 0 skipped, both at 0fa935a (`--rerun`) and after the merge. `traceability-check.mjs` passes after the merge. The merge needs `pr-gate` green again before the squash.

**Traceability:** stock 0, `size=1` and two carts are in the closest rows, which is right because no scenario names them. The Service total of #12 is 6. The conflict with #105 was in the summary table: #11 comes from `main`, #12 from this branch.

**Findings, not blocking**
1. **Optional:** `CartServiceIntegrationTest`, line 146. The changed cart gets the record only once, so the branch of `Cart.add` for a record already in the cart is not covered with two carts. An increment that reached every line of the record would be caught only by the nightly `CartApiTest.changingOneCartNeverChangesAnother`. A second `addItem(changedCart, record, 2)`, with a check of both carts, would close it.
2. **Nit:** the "Why this layer" part of that header does not say why the new risk is tested here (it depends on the SQL that the use case runs).

**Skill record of the worker:** complete, with evidence for `test-driven-development` and `write-tests`.

**Skills invoked in the review:** `review-test-pr` (0 blocking, 2 not blocking: the findings above), `test-driven-development`; `code-review-and-quality` was preloaded.
