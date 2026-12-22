## Review (round 1): CHANGES_REQUESTED

Reviewed at `763e407`. One blocking defect; the rest of the change is sound.

### Required

1. **After Back, a select can show "Any" while its filter is applied** (`frontend/src/components/filters.ts`, the `selects` in `filterForm`).
   - Steps: open `/?style=Jazz`, choose Blues, Apply, press Back. The address, the request and the pagination links say `style=Jazz`, but the Style control shows "Any". Reproduced in the desktop app's built-in browser, on a production build of this branch with a stubbed API, whenever Back reloads the page (`navigation.type` is `back_forward`, not a restore from the back/forward cache).
   - Impact: the form misstates the active filters, and changing any other filter then Apply silently drops Jazz. It breaks the "query string reflects the current filters; reloading restores them" criterion on history navigation, and it is the risk `filters-view.test.ts` names in its header.
   - Cause: the text inputs set `autocomplete = 'off'`, the selects do not, so the browser restores its saved form state over them. The saved value (`Blues`) is not an option before the facets arrive, so the select ends up empty, and `fillSelect` then keeps that as if the shopper had chosen it.
   - Fix: set `autocomplete = 'off'` on the three selects too, with a comment saying why. Checked with a temporary build (source restored): the same steps then show Jazz.
   - Done when: the steps above pass in a browser for a reloaded Back, and the handoff records it. The `pageshow` handler covers only the cached case, so keep it.

### Test adequacy (the worker's question)

- **Form wiring, bfcache and history restore:** a unit test is not the lowest layer. Vitest runs in Node with no DOM library, a new dependency is outside this task's paths, and a simulated DOM would not reproduce browser form restoration, which is what failed here. Playwright is the right layer.
- **Facets failure message:** a fixed string in a `catch`; no unit test needed.
- **Gap for the orchestrator:** the cards of Tasks 31 and 32 cover search, combined filters and year bounds, but not Back. Suggest adding "Back after changing a filter shows the earlier filters in the controls" to Task 32. Not blocking here.
- Eight mutations of the new logic (year comparison and digits, blank label, page in the address, filters in both pagination links, a dropped parameter, active option) were each caught by the suite.

### Nits (optional)

- Two comment lines were not re-wrapped: `pages/catalogue.ts` (header, "bookmarks and back/forward keep them...") and `pages/catalogue.test.ts` (header, "links at the first and last page...").

### Verified

- `npm --prefix frontend test`: 136/136, 0 skipped. `run lint` and `run typecheck`: clean.
- Browser, stubbed API: facets failure shows its message, and the search, years and active style stay usable; a choice made before late facets survives them; a reversed range marks both fields, focuses the first and does not navigate; applying from `page=2` requests `page=0`; `camarón & co` is encoded correctly; a reversed range in the address sends no `/api/records` request; a simulated `pageshow` with `persisted` resets the form and clears the error. A real bfcache restore was not observed.
- Accessibility: labels, `role="search"`, linked errors, `aria-invalid` and focus are correct. API text is set through `textContent`/`Option`, never as HTML.
- Only owned paths changed. No docs needed: no new command, configuration or endpoint.
- Not run by the reviewer: `./gradlew build` and the API smoke tests. On the PR, `actionlint`, `frontend-lint` and SonarCloud passed; `build-and-smoke` was still running when last checked.
- Worker's skill record: present, with evidence, and covers the change type.
- The handoff says the worker ran `docker compose down -v`, which wipes the database volume shared by every checkout. Do not repeat it: use plain `down`, only for a stack you started.

Skills invoked: test-driven-development, fixing-accessibility, frontend-ui-engineering, anthropic-skills:built-in-browser (plus the preloaded code-review-and-quality).

# Task 26: Frontend filters and search

**Priority:** MEDIUM

**Issue:** #10, #11

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Search box and filter controls on the catalogue page; state kept in the URL query string so results can be shared and reloaded.

**Acceptance criteria:**
- [x] Search input plus year range, label, style and format filters; label, style and format options and the year limits come from `GET /api/records/facets` (`getFacets` in the API client); combinable with pagination (changing a filter resets to the first page).
- [x] Query string reflects the current search/filters; reloading restores them; an empty search shows the whole catalogue (D9).
- [x] Validation message for an invalid year range (mirrors the API's 400).
- [x] Vitest tests for query-string ↔ state mapping.

**Verification:**
- [x] Tests pass: `npm --prefix frontend test`
- [x] Manual check: `camaron` finds `Camarón` in the browser.

**Dependencies:** 19, 20, 24

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/api/records.ts`
- `frontend/src/pages/catalogue.ts`
- `frontend/src/components/filters.ts`
- `frontend/src/state/query.ts`
- `frontend/src/state/query.test.ts`

**Estimated scope:** Medium

## Handoff (round 1)

**Summary:** the catalogue has a search box, a year range and label, style and format filters. "Apply" opens an address holding only the filters that are set, with no page (so results start at the first); reload, sharing, back/forward and the pagination links keep them. "Clear search and filters" returns to `/`.

**Files changed**
- `frontend/src/api/records.ts` (+ test): `RecordFilters`, filters in `listRecords`, `getFacets`, `filterParams`.
- `frontend/src/state/query.ts` (+ test): query string ↔ filters, catalogue addresses, year range validation.
- `frontend/src/components/filters.ts` (the form), `filters-view.ts` (+ test; options and year limits text).
- `frontend/src/pages/catalogue.ts`, `catalogue-view.ts` (+ test): filters in the request and in every page link, "no match" message.
- `frontend/src/styles.css`, `frontend/index.html` (meta description).

**Tests and results**
- `npm --prefix frontend test`: 136/136 passed (40 new). `npm --prefix frontend run lint`: clean.
- `./gradlew build :api-tests:apiSmokeTest` with the Compose stack up: BUILD SUCCESSFUL, 460 JUnit tests, 0 skipped, 0 failed.
- Browser, on the Compose stack: `camaron` + Enter finds both Camarón de la Isla records; a blank search leads to `/` with all 66 records; opening an address restores the controls; next page keeps `yearFrom=1960`; 1990 to 1980 shows the message, marks both fields, focuses the first and does not navigate; applying from `page=2` drops the page; Back restores the earlier filters; an address with a reversed range shows the message without calling `/api/records`; no horizontal scroll at 320px; no console errors.
- Not checked in a browser: the message shown when the facets request fails, and restoring the form from the back/forward cache (`pageshow` with `persisted`); Back was checked, but not whether that cache served it. No automated test covers the form's wiring; that is for Tasks 31-32.

**Skills used**
- test-driven-development: the filter and `getFacets` tests, `query.test.ts`, `filters-view.test.ts` and the filtered catalogue tests were seen failing before the code existed.
- incremental-implementation: three slices (API client and query mapping, results view, form), tests green after each.
- frontend-ui-engineering: existing CSS tokens, empty and error states, 320px check; the screenshots led to aligning the selects and removing a gap.
- fixing-accessibility: native labelled controls, `role="search"`, error linked with `aria-describedby`/`aria-invalid` and focus on the first wrong field.
- anthropic-skills:built-in-browser: the manual check.

**Decisions**
- Filters apply on submit, not on change: no control reloads the page by surprise (WCAG 3.2.2).
- Submitting is a normal page load, following D10. No client-side routing or history code.
- The year limits are shown as text and are not enforced: the API accepts 1900 to 1980, so the form does too. The years are text fields with a numeric keyboard, because `type="number"` reports non-numeric text as empty.
- Values in an address that the API would refuse (`yearFrom=abc`, `format=CD`) are ignored, like a malformed `page`. A filter value the catalogue does not have stays visible in its control.
- `catalogueView` takes the filters as a new required argument, so the existing tests pass `{}`; their expected values are unchanged.

**Documentation:** none needed. No new command, configuration or endpoint, and `docs/**` is outside this task's paths.

**Remaining issues:** none known. The local stack was removed with `docker compose down -v`. The Compose project name is shared by every checkout, so any earlier local shop database (carts added by hand) is gone too; the next start recreates the seed data.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/51 (branch `feat/26-filters-and-search`)

## Handoff (round 2)

**Summary:** after Back reloads the page, the label, style and format controls show the filters of the address again, and the next "Apply" keeps them.

**Root cause:** on a history navigation the browser restores the form's saved values. The text inputs opted out with `autocomplete="off"`; the selects did not. The restored value (the choice made just before leaving) is not among the options until the facets arrive, so the select lost its selection, and refilling it settled on "Any".

**Changes**
- `frontend/src/components/filters.ts`: `autocomplete="off"` on the three selects, set in one helper with the reason in a comment. The `pageshow` handler stays for the back/forward cache.
- `frontend/src/pages/catalogue.ts`, `catalogue.test.ts`: header comments re-wrapped (both nits).

**Tests and results**
- Browser, production build with a stub API (facets delayed by 300 ms, pages sent with `no-store` so that Back reloads): from `/?label=Columbia&style=Jazz&format=LP`, choose Blue Note, Blues and EP, Apply, go back. Navigation type `back_forward`.
  - Before the fix: address and request had the three filters, all three selects showed "Any".
  - After: Columbia, Jazz and LP. Then setting only "Year from" and applying kept all three filters.
  - The page was driven by script (`history.back()`, not the browser's Back button).
- `npm --prefix frontend test`: 136/136 passed, 0 skipped. `run lint` and `run build` (type check included): clean.
- Not run again in this round: `./gradlew build` and the API smoke tests; CI runs them on the PR.
- No automated regression test: the unit suite has no DOM and cannot reproduce the browser's form restoration (the review agrees). See the follow-up.

**Follow-up for Task 32 (for the orchestrator; card 32 not edited):** include a "Back keeps the filters" case: open a filtered catalogue, change a filter, apply, go back, and check that the controls show the earlier filters and that applying again keeps them. Make Back reload the page, because the back/forward cache hides this defect.

**Skills used**
- debugging-and-error-recovery: reproduced the defect before the fix, then repeated the same steps after it.
- test-driven-development: red and green in the browser instead of a unit test, for the reason above; full suite after the change.
- fixing-accessibility: labels, names and focus are unchanged; the controls now state their real value.

**Documentation:** none needed, no command, configuration or endpoint changed.

**Remaining issues:** a real back/forward cache restore is still unobserved.

## Review (round 2): APPROVED

Reviewed at `fe94d6b`, full diff since `763e407`. No blocking issues.

- **Finding 1 (select shows "Any" after Back): resolved.** The three selects set `autocomplete="off"` in one helper, with the reason in a comment. Re-checked by the reviewer in the built-in browser on a production build of `fe94d6b` with a stub API (facets delayed 400 ms): from `/?label=Columbia&style=Jazz&format=LP`, change all three and the search, Apply, Back. Navigation type `back_forward`; the controls show Columbia, Jazz and LP. Adding only "Year from" and applying keeps all three. No console errors.
- **Nits:** both comment headers re-wrapped. The rest of the diff is the card; no test or assertion changed.
- **Accessibility:** the selects keep their labels and names.
- **No automated regression test: acceptable under `CONSTRAINTS.md`.** No rule there is broken: nothing is skipped or weakened (F1, F2), and the lowest layer that can catch this is a real browser (F9), since the defect is the browser's own form restoration. The Playwright project arrives with Task 31. Until then nothing automated guards this fix.
- **Follow-up for the orchestrator (needed, not blocking):** card 32 does not have the case yet. Add "Back keeps the filters", with Back reloading the page, as described in the round 2 handoff; otherwise it is recorded only in this closed card.
- **Still unobserved:** a real back/forward cache restore (only a simulated `pageshow` was checked, in round 1).

Tests run by the reviewer: `npm --prefix frontend test` 136/136, 0 skipped; `run lint` and `run typecheck` clean. `./gradlew build` and the API smoke tests were not run locally; the merge waits for them in `pr-gate`.

Skills invoked: debugging-and-error-recovery, fixing-accessibility (plus the preloaded code-review-and-quality).
