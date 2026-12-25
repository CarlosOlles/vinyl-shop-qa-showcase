# Task 99: Back returns to the same place in the catalogue

**Priority:** LOW

[tag:phase-4] [tag:bugfix] [tag:frontend] [tag:S]

**Description:** A shopper who opens a record far down the list and goes back finds the list at the top when the browser reloads the page. Found by `explore-feature` at C7 and reproduced by hand: the position was 4666 before and 0 after.

**Acceptance criteria:**
- [x] After opening the last record of a page and going back with a reload, that record is in view again.
- [x] Opening another page of the catalogue, or applying a filter, still starts at the top.
- [x] When the browser restores the page from memory, its own position stays.
- [x] A UI E2E test fails without the fix. Only a browser has history and scroll positions.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [x] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/catalogue.ts` and its test
- `e2e/tests/navigation.spec.ts`

**Estimated scope:** S

**Notes:**
- Probable cause: the list is filled in after the request, too late for the browser to restore the position.
- The fixture `goBackWithReload` already exists.

## Handoff (2026-12-25, round 1)

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/130. The box of `pr-gate` above is for the reviewer, once the last run is green.
- **Cause:** the probable cause of the card was right. The HTML standard lets a browser keep trying to restore the position while content loads; Chromium stops before the records are there.
- **Fix:** the new `frontend/src/pages/catalogue-position.ts` keeps the position in `sessionStorage` when the page is left, and scrolls there when the records are shown. The key is an identifier in `history.state`, so it belongs to one visit: Back and a reload find it, a link to the same address does not. `catalogue.ts` only calls it.
- **Decisions:**
  - `history.scrollRestoration` is `manual`, so any scroll before the records arrive is the shopper's. In that case, or when a field, button or link has the focus, the page does not move.
  - After a failure, "Try again" also returns to the kept position. The focus stays on the heading, as before, so Tab continues from the top, the same as after a Back that does not fail. Leaving or reloading while the error is shown does not replace the kept position.
  - If the browser blocks its storage, the catalogue works and starts at the top.
- **Tests:** eight unit tests in `catalogue-position.dom.test.ts` for when the page moves, and `Back returns to the opened record, and the next page starts at the top` in `navigation.spec.ts` for what needs a browser. `CataloguePage` gets `heading`.
- **Seen failing:** before the fix, the E2E test (viewport ratio 0) and the two unit tests about returning. The other unit tests protect limits of the fix: with each condition of the new code removed in turn, one of them fails.
- **Checks:** `npm --prefix frontend test` 228 of 228 and coverage above the threshold; lint and type check in `frontend` and `e2e`; every Playwright test 21 of 21 and the new one 20 of 20 repeated, against the stack `t99` (removed); traceability check.
- **By hand, Chromium at 375 pixels:** Back 4678 to 4678, reload 4678, the same address opened by itself 0, after a failure and "Try again" 4678, after a filter 0, and 4678 when the filter options arrive after the records. Restored from memory (`persisted` is true, seen through the DevTools protocol because Playwright switches that cache off): 3000 to 3000.
- **Not checked:** Firefox and Safari are not installed here. The new E2E test is `@regression`, so the pull request does not run it: the first run on Linux is the nightly.
- **Documentation:** none needed. No v1 scenario describes the position, so `docs/traceability.md` stays the same, and there is no new command or setting.
- **Skills used:** `test-driven-development` (tests seen failing before the fix), `incremental-implementation` (failing tests, module, checks in the browser), `source-driven-development` (MDN and the HTML standard, linked in the code), `frontend-ui-engineering` and `fixing-accessibility` (the rules about focus), `playwright-best-practices` (assertions that wait, page object).

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer: 228 of 228 frontend tests, and against a stack of this branch (project `r99`, removed) 21 of 21 Playwright tests and `navigation.spec.ts` 25 of 25 repeated. Three conditions of the new module were removed one at a time (the guard for a page without records, the shopper who already scrolled, and the identifier of the visit), and each time a unit test failed.
