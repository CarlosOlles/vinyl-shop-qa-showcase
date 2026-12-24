# Task 71: Missing frontend tests found by the skills

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:frontend] [tag:S]

**Description:** Three cases that work today and that no test protects. From `story-to-test-cases-6`, `story-to-test-cases-7` and `explore-feature-7` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [ ] On the catalogue page, an error message of the API with HTML is shown as text and creates no element (story #8).
- [ ] On the record page, an error message of the API with HTML is shown as text and creates no element (story #9).
- [ ] When the options of the filters cannot be loaded and the shopper applies another filter, the filters that were active stay in the address (story #10).
- [ ] All three are unit tests with the emulated DOM. Each was seen failing with the page broken for a moment, and the card records the change and the message. The code of the shop does not change.
- [ ] `docs/traceability.md` has the new tests and the right totals, and the header of each file names the risk it adds.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass, `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` is green.

**Dependencies:** 47, 54

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/pages/record-detail.dom.test.ts`
- `frontend/src/components/filters.dom.test.ts`
- `docs/traceability.md` (stories #8, #9 and #10)

**Estimated scope:** S

**Notes:**
- The cases are accepted, so the skill `write-tests` can write them.
- Task 72 edits the headers of two of these files: do not run both at the same time.
