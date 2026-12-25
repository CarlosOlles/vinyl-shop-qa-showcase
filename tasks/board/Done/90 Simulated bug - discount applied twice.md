## Review (round 2, 2026-12-25): APPROVED

Reviewed at `3ecd08d`. Round 1 accepted the rest, so this round checks the corrected texts. No findings.

- **Amounts:** the row, the description of the pull request and this card say 32.00 after the change and 36.00 on the next read. They match what round 1 measured on `fe51553`, and the code of that commit. 6.00 and 34.00 are now only in this card, as the amounts of the unit test.
- **Scope of the bug:** "after any change of the records" is right: adding, changing and removing all call the wrong update.
- **Times:** GitHub received the push at 14:57:26 UTC. `build-and-smoke` was red at 15:00:01 and `pr-gate` at 15:00:21, 2 min 55 s later. "3 minutes" is right.
- **`docs/bug-log.md`:** "There are no entries yet" is gone, and the row of 89 is unchanged. `tasks/plan.md` keeps the tick of 89.
- **Scope of the change:** only the owned paths. `app/`, `frontend/`, `api-tests/`, `e2e/` and `.github/` are identical to `main`, so `Cart.java` and every test are too. No secrets, and nothing to review for security or performance.
- **Skill record:** present, with evidence, and it covers the change.

### Validation

- `./gradlew :app:test --tests '*CartTest' --tests '*CartServiceIntegrationTest' --rerun`: 68 of 68, 0 skipped. The full suite was not repeated locally.
- `node .github/scripts/traceability-check.mjs` passes.
- `pr-gate` is green on `3ecd08d`, and the branch is up to date with `main`.
- After the approval, 91 (#149, `16edb03`) was merged into the branch: the rows and ticks of 89, 90 and 91 are all kept.
- Skills invoked: `documentation-and-adrs`, `git-workflow-and-versioning`, `test-driven-development`; `code-review-and-quality` preloaded.

## Review (round 1, 2026-12-25): CHANGES_REQUESTED

Reviewed at `902c70a`. The exercise itself is right. The bug log describes the wrong damage for the shopper, and that row is the result of this task.

### Required

1. **`docs/bug-log.md`, column "Bug": the shop never showed 34.00.** The column asks what went wrong for the user. 34.00 (discount 6.00) only appears in the unit test, which reads the discount before it changes the quantity, on the same object. In the shop every request loads the cart again, so the field starts empty: the update calculates the discount of the new subtotal and then adds it once more. Tried on `fe51553` in a temporary worktree, with a temporary test through `CartService` and PostgreSQL (one copy of 20.00 with VINYL10, changed to two):

   | Read | Discount | Total |
   |---|---|---|
   | Answer to the change of quantity | 8.00 | **32.00** |
   | Next read of the cart | 4.00 | 36.00 |

   The red run agrees: `CartServiceIntegrationTest` got 4.00 instead of 2.00 for the **first** record added, which is twice the discount and not an accumulation.
   - Correct the row: the cart showed 32.00 instead of 36.00 after the change, and the right amount after a reload. It also happened when a record was added, so "each time a quantity changed" is too narrow.
   - Correct the same sentence in the description of the pull request ("cost 34.00 and not 36.00").
   - In this card, "The bug" gives 6.00 without saying that it is the amount of the unit test. Say it, and add the amount in the shop.
2. **`docs/bug-log.md`: remove "There are no entries yet: v1 has no injected bugs."** It contradicts the row below it. If 89 or 91 is merged first and already removed it, there is nothing to do.

### Nit

- The push reached GitHub at 14:57:26 UTC; 14:57:23 is the time of the commit. The result, 3 minutes, does not change.

### Checked, no findings

- **Rules of `docs/simulated-bugs.md`:** one believable mistake, a trial with its results, the red run finished before the next push, the fix in a new commit and no force-push. The first description of the pull request left the bug out and did not lie.
- **Red run 51803282713:** on `fe51553`. `CartTest` `changingAQuantityDoesNotApplyTheDiscountTwice` failed first (14:59:39, "4.00" expected, "6.00" found), then the service test; 519 tests, 2 failed. `build-and-smoke` was red at 15:00:01 and `pr-gate` at 15:00:21, as the card says.
- **Tests:** no commit of the branch touches a test. `Cart.java` is identical to `main`, and only the owned paths change.
- **Observation about the API regression:** correct, and the second row of the table above is the reason.
- **Security and performance:** nothing to review, because no code changes. No secrets in the diff.
- **Skill record:** present, with evidence, and it covers the change.

### Validation

- `./gradlew :app:test --tests '*CartTest' --tests '*CartServiceIntegrationTest'` on `902c70a`: 68 of 68, 0 skipped. The full suite was not repeated locally.
- `pr-gate` is green on `902c70a`, and the branch is up to date with `main`.
- Skills invoked: `test-driven-development`, `documentation-and-adrs`, `git-workflow-and-versioning`; `code-review-and-quality` preloaded.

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

A refactor of `Cart` that keeps the discount in a field, so that it is not calculated again on every read. Adding, changing or removing a record updates the field, and the update adds the discount of the new subtotal to the old amount instead of replacing it. The amounts depend on whether the discount was read before the change, on the same object. Going from one copy of 20.00 to two, with 10% off:

| Where | Discount | Total |
|---|---|---|
| Correct | 4.00 | 36.00 |
| In the shop, answer to the change | 8.00 | 32.00 |
| In the shop, next read of the cart | 4.00 | 36.00 |
| In the unit test, which reads the discount first | 6.00 | 34.00 |

In the shop every request loads the cart again, so the field starts empty: the update calculates the discount of the new subtotal and adds it once more. The shopper sees it twice, never three times, and only until the page is loaded again. Adding and removing a record do the same, and so does a code with a fixed amount.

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
- **Time to detection:** pushed at 14:57:26 UTC, the unit test failed at 14:59:39, `build-and-smoke` was red at 15:00:01 and `pr-gate` at 15:00:21. That is 3 minutes from the push to the red check.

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


## Handoff (round 2, 2026-12-25)

Only texts change. Both required points and the nit of the review are done.

- **Amounts tried again** on `fe51553`, in a temporary worktree that is removed, with a temporary test through `CartService` and PostgreSQL that printed them. The review is right: 32.00 after the change and 36.00 on the next read. It also showed the double discount after adding and after removing a record, and with `WELCOME5`.
- **`docs/bug-log.md`:** the row says what the shopper saw, and "There are no entries yet" is gone.
- **Description of the pull request:** same correction.
- **This card:** "The bug" of round 1 has the amounts of the shop and of the unit test, and the time of the push is the one of GitHub.
- **Tests:** none changed. The Java suite was not repeated, because no code changed since its last run (519 of 519). `traceability-check.mjs` passes. The result of `pr-gate` for this round is in the pull request.
- **Skills used:** `test-driven-development` (the bug was reproduced before its amounts were written), `documentation-and-adrs` (each number checked against that run), `git-workflow-and-versioning` (one new commit, no force-push).
- **Merge of `main`:** 89 was merged first (#148). Its row and tick stay, and the ones of 90 are added.
