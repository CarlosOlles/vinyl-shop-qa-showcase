# Task 101: Missing page tests found at C7

**Priority:** LOW

[tag:phase-4] [tag:testing] [tag:frontend] [tag:S]

**Description:** `explore-feature` found two states of the catalogue and record pages that no test checks.

**Acceptance criteria:**
- [x] On both pages, when "Try again" fails too, the error and the button are shown again, the page is not left loading, and the focus is on the heading.
- [x] The record page announces "Loading record…" and is marked busy until the record arrives.
- [x] Each test is seen failing with the page broken on purpose.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/catalogue.dom.test.ts`, `frontend/src/pages/record-detail.dom.test.ts`

**Estimated scope:** S

**Notes:**
- Unit tests in the emulated DOM are enough. The helper `held()` keeps an answer back.

## Handoff (2026-12-25, round 1)

- **Tests added (3); the pages do not change and no bug was found:**
  - `catalogue.dom.test.ts` and `record-detail.dom.test.ts`: `shows the error and the button again when trying again fails too`. The second failure has another message, so the first error cannot pass for it.
  - `record-detail.dom.test.ts`: `says that it is loading until the record arrives`, with the answer kept back by `held()`.
- **Headers and docs:** both file headers name the new risks. `docs/traceability.md` lists the new catalogue test in "Catalogue page shows an error state when the API fails". The record tests are not listed, because no scenario of story #9 covers loading or a failed request. `tasks/plan.md` is not changed: its box is ticked when the task is approved.
- **Seen failing:** 15 changes were made to the pages, one at a time, and undone. "Only" means that no other test in the two files failed.

  | Page broken on purpose | Catalogue, second failure | Record, second failure | Record, loading |
  |---|---|---|---|
  | The heading does not get the focus | fails | fails | |
  | The heading gets the focus only after a success | | fails, only | |
  | Still marked busy after an error | fails | fails, only | |
  | The second error is not shown | fails, only | fails, only | |
  | The second error has no button | fails, only | fails, only | |
  | The loading text stays next to the error | fails, only | | |
  | The loading text always stays | | fails | fails |
  | Always marked busy | | fails | fails |
  | Never marked busy | | | fails, only |
  | The loading text has no `status` role | | | fails, only |
  | No loading text | | | fails, only |

- **Checks:** `npm --prefix frontend test` 220 of 220; `run lint`, `run typecheck` and `traceability-check.mjs` pass. The Pact, API and Playwright tests were not run locally: nothing they use changed.
- **Limit:** jsdom shows the role, the text and `aria-busy`, not what a screen reader says.
- **Skills used:** `test-driven-development` (each test seen failing with the page broken, table above); `incremental-implementation` (the two test files alone first, then the whole suite); `fixing-accessibility` (its rules on focus and announcements: focus on the heading, `status` role and `aria-busy` are checked).
- **Remaining issues:** none.
- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/124

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer: 220 of 220 frontend tests, lint and type check. Two of the 15 breaks were repeated (the catalogue left busy, and the record page without its `status` role), and each new test failed as the handoff says.
