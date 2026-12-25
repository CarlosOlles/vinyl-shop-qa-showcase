# Task 88: Rules for the simulated bugs

**Priority:** HIGH

[tag:phase-4] [tag:docs] [tag:triage] [tag:S]

**Description:** Agree how a bug is put into the shop on purpose before the first one. Two of the bugs in section 6 of the plan would no longer be caught where the plan says, because the tests have grown since it was written.

**Acceptance criteria:**
- [x] A document says how a simulated bug is prepared, reviewed, merged, found, fixed and recorded, and how a reader tells it from normal work.
- [x] It says who may merge a known bug into `main`: only with the owner's yes for that pull request.
- [x] It forbids removing, weakening or leaving out a test to let a bug through, and closes the exception with the fix.
- [x] Section 6 of the plan has the bugs that the owner chose, with the layer that really catches each one.

**Verification:**
- [x] For each bug of v2, the card has the result of trying it in a throwaway worktree: which test fails first, and in which pipeline. For a bug in code that does not exist yet, it says so, and its own card checks it.
- [x] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/triage-guide.md` or a new document next to it, `docs/bug-log.md` (its introduction)
- `vinyl-shop-qa-showcase-plan.md` (section 6)
- `CLAUDE.md` (one line)

**Estimated scope:** S

**Notes:**
- **Year without a lower bound:** the plan says that only a browser test catches it. Since Task 47, `filters.dom.test.ts` checks `/?yearTo=1960`, so the pull request would stop it.
- **Prices without two decimals:** the plan says that the contract catches it. `RecordControllerTest` already checks `"19.90"`, so a slice test would be first.
- **`>=` changed to `>`:** the nightly fails below 80% of killed mutants, and the shop is near 90%. One surviving mutant is in the report but does not turn the nightly red.

## Handoff (2026-12-25, round 1)

- **Rules:** new page `docs/simulated-bugs.md`, and ADR 0010 for the decision to allow a known bug in `main` (question 10 of Phase 4).
- **Plan, section 6:** the five bugs that the owner chose, with their layers, and a table with the three that were left out and why.
- **Linked from:** `docs/bug-log.md` (introduction), `docs/triage-guide.md`, `CLAUDE.md` and the list of ADRs.

### Trials

Each change was made alone in a temporary worktree on `3a5fe60`, never pushed and removed afterwards. They ran locally, so "pipeline" is where `pr.yml` or `nightly.yml` runs that test, not a real run.

| Bug | Card | Result | Pipeline |
|---|---|---|---|
| Accents: `unaccent` only on the column | 89 | 7 of 363 backend tests fail, all in `RecordSearchTest` (slice). For example, "Camarón" finds nothing. The 14 contract tests pass | PR, `build-and-smoke` |
| `yearTo` not sent without `yearFrom` | left out | 2 of 220 frontend tests fail, both in `filters.dom.test.ts`. Lint passes | PR, `frontend` |
| Prices, `setScale` removed | left out | 2 of 363 fail, both in `RecordControllerTest`. The contract passes, because the column already has two decimals | PR, `build-and-smoke` |
| Prices, zeros removed ("19.9") | left out | 11 of 363 fail (`RecordControllerTest`, `CartControllerTest` and `CatalogueServiceIntegrationTest`) and 10 of 14 contract tests. The slice is the lowest layer | PR, `build-and-smoke` and `contract` |
| `>=` changed to `>` in the minimum order | left out | The code does not exist and will not (question 8). `:app:pitest` without changes: 65 of 73 mutants killed (89%). The run would need 7 more survivors to fall below 80% | None would be red |
| Discount applied twice | 90 | **Not tried: the code does not exist.** Its card checks it | |
| Renamed order value | 91 | **Not tried: `sort` does not exist.** Its card checks it. Similar change, the format `LP` renamed to `ALBUM`: 6 of 14 contract tests fail, and 2 of 220 frontend tests when only `openapi.yaml` changes | PR |
| Repeated record | 92 | **Not tried: `sort` does not exist.** Its card checks it. Similar change, filtered results ordered only by year: 1 of 363 fails, `filteredPageKeepsTheCatalogueOrderAndTheSize` (unit) | PR |
| Wrong order after Back | 94 | **Not tried: the control does not exist.** Its card checks it. Similar change, `autocomplete="off"` removed from the selects of the filters: the 220 frontend tests, lint, API smoke and UI smoke pass. The full UI suite fails 5 times out of 5, always and only `going back keeps the filters in the form and in the next Apply` | Nightly, `e2e` |

### For the next cards

- **91:** `filters.dom.test.ts` reads the formats from `openapi.yaml`. If Task 82 writes the same test for the orders, the `frontend` job fails first and the `contract` job does not start, because it needs `frontend`. That test must not be left out. The card already accepts another test as the first one. Also, the pact has to send the value that is renamed.
- **92:** the bug must need an order **and** a filter. A mistake that shows with filters alone is stopped on the pull request. If Task 81 tests the two together below the API, another bug is needed.
- **94:** remove the `autocomplete` and not the `form.reset()` of `pageshow`. Without the second, `filters.dom.test.ts` fails on the pull request (1 of 220).
- **92 and 94:** the rules leave the card out of the pull request with the bug. It goes in the one of the fix (93 and 95).

### Decisions to review

- The pull request with the bug leaves out that it is on purpose, but may not say anything false. The one of the fix says it and links back.
- If the nightly does not find the bug, or the fix has to wait, the bug is reverted first.
- An agent that does the triage works in a copy without the cards, the plan and the rules, because they contain the answer.

### Remaining issue

`docs/ai-assisted-development.md`, section 5, says that these pull requests are made by hand, outside the orchestrator. Cards 89 to 95 are on the board and stop with `NEEDS-OWNER`, as if a worker did them. That file is not owned by this task, so it was not changed. The new rules work in both cases, but the section should be corrected before Task 89.

- **Checks:** `traceability-check.mjs` passes. No code or test changed.
- **Skills used:** `documentation-and-adrs` (ADR 0010 with its alternatives, in the format of the project), `test-driven-development` (every trial shows which test fails with the bug; frontend suite seen green first).
- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/129

## Review (2026-12-25): APPROVED

One finding, corrected by the reviewer in this pull request: section 5 of `docs/ai-assisted-development.md` still said that these bugs are made by hand, outside the board. It now agrees with the new rules, so the remaining issue of the handoff is closed.

Checked again by the reviewer: with `unaccent` only on the column, the same 7 tests of `RecordSearchTest` fail, 7 of 38. The other trials were not repeated.
