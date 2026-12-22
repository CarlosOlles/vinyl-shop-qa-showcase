# Task 38: Traceability, triage guide and bug log

**Priority:** LOW

[tag:phase-1] [tag:docs] [tag:S]

**Description:** The QA documents that make the repo readable for a reviewer: traceability from v1 acceptance criteria to tests per layer, the triage guide and the bug log skeleton.

**Acceptance criteria:**
- [x] `docs/traceability.md`: every Gherkin scenario in the v1 issues (Task 39) → tests and layer.
- [x] `docs/triage-guide.md`: categories (product, test, data, infrastructure, flaky), how to decide, what goes into the bug issue.
- [x] `docs/bug-log.md` with columns: bug, PR that introduced it, test and layer that caught it, where (PR / nightly), time to detection; no rows yet (the bugs in the plan, section 6, are injected from v2 on).

**Verification:**
- [x] Manual check: every v1 criterion has at least one test; links resolve.

**Dependencies:** 32, 39, C5

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/traceability.md`
- `docs/triage-guide.md`
- `docs/bug-log.md`

**Estimated scope:** Small

---

## Handoff (worker, round 1, 2026-12-22)

**Summary**
- `docs/traceability.md`: the 45 Gherkin scenarios of issues #8 to #12, each with the tests that prove it and their layer, plus a count per layer. Every scenario has at least one test.
- `docs/triage-guide.md`: the five categories, how to decide between them, where to look, how to find the change that caused a nightly failure, and what goes into the bug issue (the fields of the existing form).
- `docs/bug-log.md`: the five columns of this card, no rows, and how to fill one in.

**Known gaps in the tests** (for the orchestrator; nothing was fixed here). The same list, with what is tested today, is in `docs/traceability.md`:

1. **#10, filters in the address:** no test changes a filter while on page 2 of a filtered list, or reloads a page that has filters.
2. **#10, invalid year range:** no test enters a "from" year later than the "to" year in the form. The rule and a typed address are tested.
3. **#10, filter options:** no test compares the options of the format control with the API's formats.
4. **#8, error state:** no test opens the catalogue page while the API answers with an error status. Only a lost connection is tested on the page.
5. **#12, cart after a reload:** no browser test reloads with two records and a changed quantity.
6. **#8, size cap:** no test gets a page cut off at 100, because the seed has 66 records. The size sent to the query is tested, so this one matters least.

1 to 4 fit `filters.dom.test.ts` and `catalogue.dom.test.ts`, except the reload in 1, which needs a browser like 5.

**Verification**
- Every test in the matrix was read before it was listed.
- A script, kept out of the repository, compared the document with the live issues and the code: 45 scenarios with the same names and order, 172 test references that exist at the layer stated, correct counts, and 58 links and anchors that resolve. It failed before the documents existed, and it reported all five errors planted in a copy.
- The labels in the triage guide exist (`gh label list`), and its field table matches `bug-report.yml`.
- No test suite was run for this change, which touches only documents, except `catalogue.dom.test.ts` (8 of 8) to check a command in the guide. The full build runs in the pull request.

**Decisions to check in review**
- Time to detection runs from the push to the failed check on a pull request, and from the merge to the failed run at night. The plan names the column but does not define it.
- An outage outside the project that is already over needs no issue unless it comes back.
- The guide names no artifact files, because Task 34 is changing them. It describes the nightly as the test strategy does, although the pipeline arrives with Task 35.

**Other findings**
- Issues #8 and #12 are still open although v1 is complete. They were not changed.
- Issue #11 planned an accent-insensitive search in the API E2E suite. `CartApiTest` searches for `camaron` but does not check which artist it finds. The rule itself is tested against PostgreSQL and in the browser.
- Nothing checks automatically that the matrix stays correct when a test is renamed. The script could become a CI check in a task of its own.

**Skills used**
- documentation-and-adrs: its check of documents against the code and its prose review shaped the known gaps and the wording that does not depend on Task 34.
- test-driven-development: the checking script was written first and seen failing, then passing.

Considered and not invoked: ci-cd-and-automation (no pipeline change).

**Files changed:** the three documents and this card. No other document needs a change: the test strategy, ADR 0002, `CONSTRAINTS.md` and the pull request template already refer to these files.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/65
