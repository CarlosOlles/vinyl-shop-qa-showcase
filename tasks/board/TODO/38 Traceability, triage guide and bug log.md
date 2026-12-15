# Task 38: Traceability, triage guide and bug log

**Priority:** LOW

[tag:phase-1] [tag:docs] [tag:S]

**Description:** The QA documents that make the repo readable for a reviewer: traceability from v1 acceptance criteria to tests per layer, the triage guide and the bug log skeleton.

**Acceptance criteria:**
- [ ] `docs/traceability.md`: every Gherkin scenario in the v1 issues (Task 39) → tests and layer.
- [ ] `docs/triage-guide.md`: categories (product, test, data, infrastructure, flaky), how to decide, what goes into the bug issue.
- [ ] `docs/bug-log.md` with columns: bug, PR that introduced it, test and layer that caught it, where (PR / nightly), time to detection; no rows yet (the bugs in the plan, section 6, are injected from v2 on).

**Verification:**
- [ ] Manual check: every v1 criterion has at least one test; links resolve.

**Dependencies:** 32, 39, C5

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/traceability.md`
- `docs/triage-guide.md`
- `docs/bug-log.md`

**Estimated scope:** Small
