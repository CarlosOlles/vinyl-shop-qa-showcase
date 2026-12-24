# Task 101: Missing page tests found at C7

**Priority:** LOW

[tag:phase-4] [tag:testing] [tag:frontend] [tag:S]

**Description:** `explore-feature` found two states of the catalogue and record pages that no test checks.

**Acceptance criteria:**
- [ ] On both pages, when "Try again" fails too, the error and the button are shown again, the page is not left loading, and the focus is on the heading.
- [ ] The record page announces "Loading record…" and is marked busy until the record arrives.
- [ ] Each test is seen failing with the page broken on purpose.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [ ] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/pages/record-detail.dom.test.ts`

**Estimated scope:** S

**Notes:**
- Unit tests in the emulated DOM are enough. The helper `held()` keeps an answer back.
