# Task 25: Frontend record detail page

**Priority:** MEDIUM

**Issue:** #9

[tag:phase-1] [tag:frontend] [tag:S]

**Description:** Record detail page (`record.html?id=<id>`) reached from the catalogue, showing every field and an "Add to cart" button (wired in Task 27); a missing or invalid id shows a friendly message.

**Acceptance criteria:**
- [ ] `getRecord` in the API client; detail page reads `id` from the query string and shows all fields and the formatted price.
- [ ] Not-found state for a missing record (404) and for a missing or malformed `id` (no API call).
- [ ] Vitest tests for rendering and the not-found states.

**Verification:**
- [ ] Tests pass: `npm --prefix frontend test`
- [ ] Manual check: opening `record.html?id=<id>` directly (deep link) and reloading it both work.

**Dependencies:** 18, 24

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/record.html`
- `frontend/src/api/records.ts`
- `frontend/src/pages/record-detail.ts`
- `frontend/src/pages/record-detail.test.ts`

**Estimated scope:** Small
