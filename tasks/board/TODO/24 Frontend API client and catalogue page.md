# Task 24: Frontend API client and catalogue page

**Priority:** HIGH

**Issue:** #8

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Typed API client in `frontend/src/api/` and the catalogue page (`index.html`) with pagination. The client is the unit Pact will test later, so it must hold all HTTP details. Multi-page app (D10): each page is its own HTML file with its own entry module.

**Acceptance criteria:**
- [ ] `src/api/` exposes typed functions (`listRecords`, …) and maps Problem Details to a typed error.
- [ ] Shared layout module (header with links to the catalogue and the cart) imported by every page.
- [ ] Catalogue page lists records with pagination controls; the current page is in the query string (`/?page=2`, one-based for people; the API's `page` is zero-based, Task 15, and a single unit-tested function maps between them), so reload and back/forward keep it; loading, empty and error states; each record links to `record.html?id=<id>`.
- [ ] Accessible markup (semantic HTML, labelled controls) and `data-testid` only where roles are not enough.
- [ ] Vitest unit tests for rendering logic.

**Verification:**
- [ ] Tests pass: `npm --prefix frontend test`
- [ ] Manual check: Compose stack → catalogue paginates in the browser and a reload keeps the page.

**Dependencies:** 07, 17, C3

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/index.html`
- `frontend/src/api/client.ts`
- `frontend/src/api/records.ts`
- `frontend/src/layout/header.ts`
- `frontend/src/pages/catalogue.ts`
- `frontend/src/pages/catalogue.test.ts`

**Estimated scope:** Medium
