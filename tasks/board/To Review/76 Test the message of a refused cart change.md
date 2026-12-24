# Task 76: Test the message of a refused cart change

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:frontend] [tag:S]

**Description:** Since Task 68, no test checks "The cart could not be changed. Check your connection and try again." With that text emptied, all the tests pass. The cart page still shows it when a change is refused with a 404 and the cart then cannot be read. Found in the review of Task 68; approved by the owner on 2026-12-24.

**Acceptance criteria:**
- [x] A unit test with the emulated DOM covers that case: the change is refused with a 404, reading the cart fails in the network, and the page shows the message as an error with the last cart that the server sent.
- [x] The test was seen failing with the text emptied for a moment, and the card records the change and the message. The code of the shop does not change.
- [x] `docs/traceability.md` has the new test and the right totals.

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

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/119

**Summary:** one new test in `frontend/src/pages/cart.dom.test.ts`, "says that the change failed when it is refused and the cart cannot be read". The quantity goes from 1 to 3, the change gets a 404 and the next read of the cart fails in the network. The page shows the message as an error, and both records, their quantities and the total of the last cart the server sent. The code of the shop did not change.

**Seen failing** (each change to `frontend/src/pages/cart.ts` was made for a moment and restored):

| Change | Result |
|---|---|
| The text in `changeErrorMessage` emptied | Only the new test fails: `AssertionError: expected [] to deeply equal [ Array(1) ]`, expected "The cart could not be changed. Check your connection and try again." |
| `showCart(cartStore.lastConfirmed())` removed | The new test fails: `expected '3' to be '1'` (two others fail too) |
| The error style not set (`notify` without `true`) | The new test fails: `expected [] to deeply equal [ Array(1) ]` (four others fail too) |

**Files:** `frontend/src/pages/cart.dom.test.ts`, `docs/traceability.md`, this card.

**Tests:** `npm --prefix frontend test` 200/200; `run lint` and `run typecheck` pass; `traceability-check.mjs` passes (194 references, 45 scenarios). Backend, contract, API and browser suites not run locally: no shop code changed. `pr-gate` runs on the pull request.

**Skills used:**
- `test-driven-development`: the test was seen failing for each of the three behaviours it checks.
- `write-tests`: wrote the test and its row from the accepted case, and proved the first failure.

**Decisions:** the test is listed under "Change the quantity" of story #12. The summary table counts scenarios, and that one already had a unit test, so the totals stay the same. No scenario describes a refused change, so this is the closest row.

**Documentation:** only `docs/traceability.md`; nothing the shop or the commands do has changed.

**Remaining issues:** none.
