# Task 76: Test the message of a refused cart change

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:frontend] [tag:S]

**Description:** Since Task 68, no test checks "The cart could not be changed. Check your connection and try again." With that text emptied, all the tests pass. The cart page still shows it when a change is refused with a 404 and the cart then cannot be read. Found in the review of Task 68; approved by the owner on 2026-12-24.

**Acceptance criteria:**
- [ ] A unit test with the emulated DOM covers that case: the change is refused with a 404, reading the cart fails in the network, and the page shows the message as an error with the last cart that the server sent.
- [ ] The test was seen failing with the text emptied for a moment, and the card records the change and the message. The code of the shop does not change.
- [ ] `docs/traceability.md` has the new test and the right totals.

**Verification:**
- [ ] `npm --prefix frontend test`, `run lint` and `run typecheck` pass, `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` is green.

**Dependencies:** 68

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/cart.dom.test.ts`
- `docs/traceability.md` (story #12)

**Estimated scope:** S

**Notes:**
- The case is accepted, so the skill `write-tests` can write it.
