# Task 90: Simulated bug: discount applied twice

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:backend] [tag:S]

**Description:** A change in the cart applies the discount again each time a quantity changes.

**Acceptance criteria:**
- [x] The pull request looks like normal work, and `pr-gate` goes red because of a unit test of the cart. The card has the link to the red run and the first test that failed at the lowest layer, also if it is another one.
- [x] The bug is fixed in the same pull request, without changing the test that caught it. Only the green version is merged.
- [x] `docs/bug-log.md` has its row: what caught it, `PR`, and the time from the push to the red check.

**Verification:**
- [x] The final diff against `main` has the refactor without the bug, or only the row and this card.
- [x] No test was removed, skipped or weakened.
- [x] `pr-gate` is green.

**Dependencies:** 88, C9

**Parent:** None

**Children:** None

**Files likely touched:**
- `Cart.java`
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- The bug never reaches `main`.
- If the pull request stays green, stop: that is a missing test, and it is a finding.

## Handoff (round 1, 2026-12-25)

Pull request: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/147

### The bug

A refactor of `Cart` that keeps the discount in a field, so that it is not calculated again on every read. Adding, changing or removing a record updates the field, and the update adds the discount of the new subtotal to the old amount instead of replacing it. With 10% off, going from one copy of 20.00 to two gives a discount of 6.00 instead of 4.00.

### Trial, before the pull request

In a temporary worktree from `main` (`9e5b9ed`), never pushed and removed afterwards. The stack ran as its own Compose project and image (`t90`), also removed.

| Check | Result | Pipeline |
|---|---|---|
| `CartTest` `changingAQuantityDoesNotApplyTheDiscountTwice` (**unit, the lowest layer**) | Fails | Pull request |
| `CartServiceIntegrationTest` `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal` (service) | Fails | Pull request |
| The other tests of `./gradlew build`, with the frontend, the provider side of the contract and the OpenAPI baseline | Pass | Pull request |
| API smoke, 8 tests | Pass | Pull request |
| API regression, 44 tests | Pass | Nightly |
| UI: the `@smoke` test | Passes | Pull request |
| UI: `cart.spec.ts` `a discount code follows a change of quantity and is still there after a reload` | Fails; the other 23 pass | Nightly |

Not run in the trial: the Pact consumer tests, the linters, the dependency scan and the script checks. The bug only touches Java, and the red run has them all green.

### Red run

- Run: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51803282713, on commit `fe51553`. `pr-gate`, `build-and-smoke` and `test-summary` are red; the other jobs are green.
- The first test that failed is also the one at the lowest layer: `CartTest` > `Discount` > `changingAQuantityDoesNotApplyTheDiscountTwice()`.

```
org.opentest4j.AssertionFailedError:
Expecting actual's toString() to return:
  "4.00"
but was:
  "6.00"
    at CartTest$Discount.assertAmounts(CartTest.java:460)
    at CartTest$Discount.changingAQuantityDoesNotApplyTheDiscountTwice(CartTest.java:491)
```

- `CartServiceIntegrationTest` `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal` failed 10 seconds later: `"2.00"` expected, `"4.00"` found.
- 519 tests, 2 failed. The API and UI smoke tests did not run, because the build stops before them.
- **Time to detection:** pushed at 14:57:23 UTC, the unit test failed at 14:59:39, `build-and-smoke` was red at 15:00:01 and `pr-gate` at 15:00:21. That is 3 minutes from the push to the red check.

### Fix

A new commit in the same pull request, with no rewritten history. The discount is calculated on every read again, as Task 85 decided, so there is nothing that a change could apply twice. Keeping the field and correcting the update was possible too, but it saves a sum over a few lines and brings back the risk. `Cart.java` is therefore the same as in `main`, and the final diff has only the row, the plan and this card.

### Tests

- No test was changed, removed or skipped.
- `./gradlew :app:test` after the fix: 519 of 519, 0 skipped. The test that caught the bug passes without changes.
- `pr-gate` with the fix is green on commit `9ccc214`: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51804059944. The commit after it only has this card.

### Observations

- **The API regression did not see the bug.** `CartApiTest` `aDiscountCodeFollowsTheCartUntilItIsRemoved` changes the quantity and then reads the cart with a new `GET`. The wrong amount was only in the answer to the `PATCH`, because the field was not stored. It is not a missing test, because the service test checks the cart that the `PATCH` returns. The comment of the API test ("a discount that was stored, or taken off twice, is wrong from here on") promises a little more than it checks.
- `docs/bug-log.md` still says "There are no entries yet" above the table. This task owns only its row, so whoever merges the first of 89, 90 and 91 should take that sentence out.

### Documentation

- `docs/bug-log.md`: the row. `tasks/plan.md`: 90 ticked. No other document changes, because the shop does not change.

### Skills used

- `test-driven-development`: the existing unit test was seen red with the bug and green after the fix, unchanged.
- `git-workflow-and-versioning`: the bug, the fix and the records are separate commits, and nothing was force-pushed.
- `documentation-and-adrs`: the row and this handoff. No ADR, because no decision changes.
- `incremental-implementation`: trial, bug, red run, fix and records, each checked before the next.
