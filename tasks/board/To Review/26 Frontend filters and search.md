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
