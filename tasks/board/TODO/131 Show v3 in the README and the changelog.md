# Task 131: Show v3 in the README and the changelog

**Priority:** MEDIUM

[tag:phase-5] [tag:docs] [tag:S]

**Description:** A visitor sees what v3 adds and what its bugs showed, without reading the board.

**Acceptance criteria:**
- [ ] The README has the features, the screenshots and the numbers of v3, and says that the shop is a demo without payments.
- [ ] `CHANGELOG.md` describes v3 and links to its bugs in the bug log.
- [ ] `docs/test-strategy.md` says how login and orders are tested, and at which layers.
- [ ] Every number is measured in this task or links to the run that it comes from.

**Verification:**
- [ ] Every link and image works on GitHub.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 130

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md` and its images, `CHANGELOG.md`
- `docs/test-strategy.md`

**Estimated scope:** S
