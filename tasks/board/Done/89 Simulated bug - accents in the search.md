# Task 89: Simulated bug: accents in the search

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:backend] [tag:S]

**Description:** A refactor of the search query applies `unaccent` to the column and forgets the search term. Searching with an accent finds nothing.

**Acceptance criteria:**
- [x] The pull request looks like normal work, and `pr-gate` goes red because of the search tests against PostgreSQL (`RecordSearchTest`). The card has the link to the red run and the first test that failed at the lowest layer, also if it is another one.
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
- `RecordSpecifications.java`
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- The bug never reaches `main`.
- If the pull request stays green, stop: that is a missing test, and it is a finding.

## Handoff (round 1, 2026-12-25)

### The bug

The refactor moves the comparison of a column with the search term, written twice, to a private method, `RecordSpecifications.contains`. In the first commit (`bdd59ff`) that method used `cb.lower(term)` instead of `folded(cb, term)`: the column lost its accents and the term did not.

### Trial, before the pull request

In a temporary worktree on `9e5b9ed`, never pushed and removed afterwards. It ran what `pr.yml` runs:

| Check | Result with the bug |
|---|---|
| `:app:test` (`build-and-smoke`) | **7 of 519 fail**, all in `RecordSearchTest` (integration slice) |
| Pipeline scripts, `actionlint`, traceability, dependency scan | Pass |
| Frontend lint and tests (298), lint and types of `e2e/` | Pass |
| `contractTest` and `openApiCheck` | Pass |
| API smoke and UI smoke, against an own stack | Pass. In the pipeline they do not start, because the build fails before |

So only the slice stops this bug on a pull request. In that stack, `q=Camarón` gave 0 records and `q=camaron` gave 2.

### Red run on the pull request

- **Run:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51803405357, on `bdd59ff`. `build-and-smoke`, `test-summary` and `pr-gate` failed; the other jobs passed.
- **First test that failed, at the lowest layer:** `RecordSearchTest`, `artistSearchIgnoresCaseAndAccents`, case "CAMARÓN" finds "Camarón de la Isla". Its message: `java.lang.AssertionError: Expecting actual not to be empty`.
- **The other six**, in the same class: the cases "Camarón", "PEÑA" and "nírvána" of that test, `fullWidthUnderscoreMatchesLiterally`, `fullWidthPercentMatchesLiterally` and `fullWidthBackslashMatchesLiterally`. The last three fail because `unaccent` also turns the full-width characters of the term into plain ones.
- **Times (UTC):** push 14:58:29, `build-and-smoke` failed 15:00:58 (2 min 29 s), `pr-gate` failed 15:01:24 (2 min 55 s).

### The correction

- `0d8848f`, a new commit in the same pull request: `contains` uses `folded` for both sides. No test changed.
- `./gradlew build` without the contract and frontend tests, as in the pipeline: 519 of 519 pass, 0 skipped, with the 38 of `RecordSearchTest`.
- **Green run of the correction:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51804162929. The commit after it has only documents, and its own run is on the pull request.
- The diff against `main` is the refactor without the bug, the row of the bug log, the tick in the plan and this card.

### Documentation

- `docs/bug-log.md`: its row. No other document changes, because the search works as before.
- **Left for the reviewer:** the sentence "There are no entries yet: v1 has no injected bugs." in `docs/bug-log.md` is no longer true with this row. This task owns only its row, and Tasks 90 and 91 add theirs at the same time, so it is not changed here. The first of the three to merge should remove it.

### Skills used

- `test-driven-development`: `RecordSearchTest` seen red with the bug, in the trial and in the pipeline, and green after the correction, without changes.
- `git-workflow-and-versioning`: one commit for the refactor, one for the correction and one for the documents; the branch was not rewritten.
- `documentation-and-adrs`: the row and this handoff, with their numbers taken from the runs. No ADR, because there is no new decision.

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/148

## Review report (round 1, 2026-12-25)

**Verdict: APPROVED.** No blocking findings. Reviewed at `4a55d25`.

- **The merged code has no bug.** `contains` applies `folded` to the column and to the term, as `main` did before. `search` still joins artist and title with OR, the term is still a bound parameter, and the null character is still handled first. The SQL has the same comparisons, so there is no new cost.
- **Rules of `docs/simulated-bugs.md`:** no test, threshold or pipeline check changed. The correction is a new commit, the branch was not rewritten, and the pull request now says that the bug was simulated. Its first description did not claim that the behaviour was unchanged.
- **Red run [51803405357](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51803405357), read from its log:** on `bdd59ff`, 519 tests and 7 failed, all in `RecordSearchTest`. The first is `artistSearchIgnoresCaseAndAccents`, "CAMARÓN", with "Expecting actual not to be empty". The other six are the ones in the card.
- **Times, from the GitHub API:** push 14:58:29, `build-and-smoke` failed 15:00:58 (2 min 29 s), `pr-gate` failed 15:01:24 (26 s later). They match the card and the bug log.
- **Tests run by the reviewer:** `./gradlew :app:test --rerun`: 519 of 519 pass, 0 skipped, 38 of them in `RecordSearchTest`. `traceability-check.mjs` passes. `pr-gate` was green on `4a55d25`.
- **Not run again by the reviewer:** the trial in the temporary worktree, with its `q=Camarón` and smoke results. Those are the worker's.
- **Skill record of the worker:** complete, with evidence. The change uses no new library API.
- **Changed by the reviewer:** removed "There are no entries yet" from `docs/bug-log.md`, as the dispatch asked, because this is the first row to merge.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`, `security-and-hardening`, `performance-optimization`.
