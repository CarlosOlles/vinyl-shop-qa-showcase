# Task 91: Simulated bug: renamed order value

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:contract] [tag:S]

**Description:** A backend refactor renames one value of `sort`. The developer updates the backend tests and the OpenAPI baseline, as they would, but not the frontend, which still sends the old value. It takes the place of the bug of the price format, which a slice test would catch before the contract.

**Acceptance criteria:**
- [ ] The pull request looks like normal work, and `pr-gate` goes red because of the provider verification of the pact. The card has the link to the red run and the first test that failed at the lowest layer, also if it is another one.
- [ ] The bug is fixed in the same pull request, without changing the test that caught it. Only the green version is merged.
- [ ] `docs/bug-log.md` has its row: what caught it, `PR`, and the time from the push to the red check.

**Verification:**
- [ ] The final diff against `main` has the refactor without the bug, or only the row and this card.
- [ ] No test was removed, skipped or weakened.
- [ ] `pr-gate` is green.

**Dependencies:** 88, C9

**Parent:** None

**Children:** None

**Files likely touched:**
- The type of the order in `domain`, `docs/openapi.yaml`
- `docs/bug-log.md`

**Estimated scope:** S

**Notes:**
- The bug never reaches `main`.
- If the pull request stays green, stop: that is a missing test, and it is a finding.
