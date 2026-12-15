# Task 26: Frontend filters and search

**Priority:** MEDIUM

**Issue:** #10, #11

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Search box and filter controls on the catalogue page; state kept in the URL query string so results can be shared and reloaded.

**Acceptance criteria:**
- [ ] Search input plus year range, label, style and format filters; label, style and format options and the year limits come from `GET /api/records/facets` (`getFacets` in the API client); combinable with pagination (changing a filter resets to the first page).
- [ ] Query string reflects the current search/filters; reloading restores them; an empty search shows the whole catalogue (D9).
- [ ] Validation message for an invalid year range (mirrors the API's 400).
- [ ] Vitest tests for query-string ↔ state mapping.

**Verification:**
- [ ] Tests pass: `npm --prefix frontend test`
- [ ] Manual check: `camaron` finds `Camarón` in the browser.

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
