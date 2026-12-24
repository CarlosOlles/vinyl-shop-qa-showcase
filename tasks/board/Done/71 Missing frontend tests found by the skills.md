# Task 71: Missing frontend tests found by the skills

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:frontend] [tag:S]

**Description:** Three cases that work today and that no test protects. From `story-to-test-cases-6`, `story-to-test-cases-7` and `explore-feature-7` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [x] On the catalogue page, an error message of the API with HTML is shown as text and creates no element (story #8).
- [x] On the record page, an error message of the API with HTML is shown as text and creates no element (story #9).
- [x] When the options of the filters cannot be loaded and the shopper applies another filter, the filters that were active stay in the address (story #10).
- [x] All three are unit tests with the emulated DOM. Each was seen failing with the page broken for a moment, and the card records the change and the message. The code of the shop does not change.
- [x] `docs/traceability.md` has the new tests and the right totals, and the header of each file names the risk it adds.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass, `node .github/scripts/traceability-check.mjs` passes, and `pr-gate` is green.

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

## Handoff (2026-12-24, round 1)

**Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/109

Three tests, no change in the code of the shop. The local checks pass, and `pr-gate` runs on the pull request.

**How each test was seen failing** (one break at a time, then the file was restored; each time 1 test failed and the other 179 passed)

| Test | Change in the shop | Message |
|---|---|---|
| `catalogue.dom.test.ts`: `shows the detail of an error as text, never as HTML` | `catalogue.ts`, `case 'error'`: `message.innerHTML = view.message` instead of the text of `element()` | `expected [ 'No records for  today.' ] to deeply equal [ Array(1) ]` (the detail with the `<img>` was expected) |
| `record-detail.dom.test.ts`: `shows the detail of an error as text, never as HTML` | `record-detail.ts`, `case 'error'`: the same | `expected [ 'No record for  today.' ] to deeply equal [ Array(1) ]` |
| `filters.dom.test.ts`: `keeps the active filters when the options cannot be loaded and another is added` | `filters.ts`, in the `catch` of `loadFacets`: `for (const s of Object.values(selects)) s.replaceChildren(new Option('Any', ''));` | `expected [ '/?q=miles&yearFrom=1959' ] to deeply equal [ Array(1) ]` (label, style and format were expected too) |

**Files changed:** the three test files (one test and the risk in the header of each), `docs/traceability.md` (one test in each of three rows) and this card.

**Checks:** `npm --prefix frontend test` 180 of 180; `run lint` and `run typecheck` pass; `traceability-check.mjs` passes (181 references, 45 scenarios); `git diff` of the shop is empty.

**Decisions**
- The errors are a 400, not a 500: the API replaces the detail of every 5xx with a fixed sentence, and only a 4xx can repeat a value it received. The text of the detail is invented.
- The filter added is the search: when the options fail, each list offers only "Any" and its active value.
- The summary table of `docs/traceability.md` does not change, because the three scenarios already had a unit test.

**To look at in the review:** story #9 has no scenario about an error of the API, so its test is in the nearest row, "Friendly message for a missing record", although a 400 is not a missing record. The card asks for the test to be in the document. A new scenario in the story would be more exact, but that is a decision of the owner.

**Documentation:** only `docs/traceability.md`. No command, configuration or behaviour changes.

**Skills used**
- `write-tests`: wrote the three tests, broke the shop for each one and restored it. Its result was checked against the diff, and the module was run again afterwards.
- `test-driven-development`: the behaviour already exists, so the red step is the break in the table above.
- Skipped: `incremental-implementation` (three independent tests, no shop code) and `frontend-ui-engineering` (no page changes).

## Review (2026-12-24, round 1): APPROVED

Reviewed `d1a8117`, then merged with `main` (`4699d06`). No blocking finding.

**Checks run by the reviewer on the merged branch**
- `npm --prefix frontend test`: 180 of 180. `run lint` and `run typecheck` pass.
- `node .github/scripts/traceability-check.mjs`: 184 references, 45 scenarios, summary table right.
- One break per new test, one at a time and then undone. Each time only the new test failed, and the other 179 passed:

| Break | Test that failed | Message |
|---|---|---|
| `catalogue.ts`, `case 'error'`: `innerHTML` instead of text | `shows the detail of an error as text, never as HTML` | `expected [ 'No records for  today.' ] to deeply equal [ Array(1) ]` |
| `record-detail.ts`, `case 'error'`: the same | `shows the detail of an error as text, never as HTML` | `expected [ 'No record for  today.' ] to deeply equal [ Array(1) ]` |
| `filters.ts`, `catch` of `loadFacets`: only the style list is emptied (narrower than the worker's break) | `keeps the active filters when the options cannot be loaded and another is added` | `expected [ Array(1) ] to deeply equal [ Array(1) ]` |

**Acceptance criteria:** all met. The code of the shop does not change, and nothing outside the owned paths does. The headers name the added risk, and unit with the emulated DOM is the lowest layer that sees these elements.

**Findings**
1. Optional, `docs/traceability.md`, story #9, "Friendly message for a missing record": the new test does not prove that scenario. The scenario is about a "record not found" message, and the test answers a 400 and checks the general error state. The document says that only the tests that prove a scenario are listed. It does not block: the card asks for the new tests to be in the document, story #9 has no better row, the handoff says so openly, and no total is inflated (the row already had unit tests). To make it exact, the owner can add a scenario about an API error to story #9 and move the test there, or take the test out of the row.

**Skill record of the worker:** `write-tests` and `test-driven-development`, both with evidence (the breaks and their messages, repeated above).

**Skills used in the review:** `code-review-and-quality`, `test-driven-development`, `review-test-pr` (0 blocking, 1 not blocking: the finding above).
