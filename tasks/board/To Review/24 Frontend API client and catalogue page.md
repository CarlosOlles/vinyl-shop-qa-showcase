# Task 24: Frontend API client and catalogue page

**Priority:** HIGH

**Issue:** #8

[tag:phase-1] [tag:frontend] [tag:M]

**Description:** Typed API client in `frontend/src/api/` and the catalogue page (`index.html`) with pagination. The client is the unit Pact will test later, so it must hold all HTTP details. Multi-page app (D10): each page is its own HTML file with its own entry module.

**Acceptance criteria:**
- [x] `src/api/` exposes typed functions (`listRecords`, …) and maps Problem Details to a typed error.
- [x] Shared layout module (header with links to the catalogue and the cart) imported by every page.
- [x] Catalogue page lists records with pagination controls; the current page is in the query string (`/?page=2`, one-based for people; the API's `page` is zero-based, Task 15, and a single unit-tested function maps between them), so reload and back/forward keep it; loading, empty and error states; each record links to `record.html?id=<id>`.
- [x] Accessible markup (semantic HTML, labelled controls) and `data-testid` only where roles are not enough.
- [x] Vitest unit tests for rendering logic.

**Verification:**
- [x] Tests pass: `npm --prefix frontend test`
- [x] Manual check: Compose stack → catalogue paginates in the browser and a reload keeps the page.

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

## Handoff (worker, round 1, 2026-12-17)

**Summary.** Typed API client, shared header, and the catalogue page with pagination. The page number lives in the query string (`/?page=2`), and the pagination controls are plain links, so reload, bookmarks and back/forward keep the page with no client-side routing. All decisions (query parsing, the one-based to zero-based mapping, and the list, empty, out-of-range and error views) are pure functions in `catalogue-view.ts`, unit tested in Node. `catalogue.ts` only builds DOM from them, always with `textContent`.

**Files added/changed** (all under `frontend/`):
- `src/api/client.ts` (new): `getJson<T>(path, fetchFn?)` is the only `fetch` call. `ApiError` (`status`, `title`, `detail`) is built from Problem Details. If the body is not `application/problem+json`, or has no `detail`, a fixed sentence with the HTTP status replaces it.
- `src/api/records.ts` (new): the `RecordSummary`, `Format` and `Page<T>` types mirror `RecordDto` and `PageResponse`. `listRecords({ page, size? }, fetchFn?)` sends `page` and sends `size` only when it is given (the page uses the API default of 20).
- `src/layout/header.ts` (new): `navLinks(pathname)` (pure; marks the current page with `aria-current="page"`) and `renderHeader()`, which adds `<header>` with the brand link and `<nav aria-label="Main">`. It also imports `src/styles.css`.
- `src/styles.css` (new): small token-based stylesheet; responsive grid; visible `:focus-visible`; colours chosen for at least 4.5:1 contrast.
- `src/pages/catalogue-view.ts` (new): `pageFromSearch`, `toApiPage` (the single mapping), `catalogueView`, `errorView`.
- `src/pages/catalogue.ts`: replaced the placeholder with the page (loading state is `role="status"` plus `aria-busy` on the section; the error state is `role="alert"` with a "Try again" button).
- `src/pages/cart.ts`, `src/pages/record.ts`: import and call `renderHeader()` (two lines each). The criterion says every page uses the header. These files are under `frontend/src/**` but outside the dispatch's parenthetical; Tasks 25 and 27 will replace their bodies.
- `src/shared/page.ts`: comment only (it said the header would go there).
- `index.html`: meta description.
- Tests (new): `src/api/client.test.ts`, `src/api/records.test.ts`, `src/layout/header.test.ts`, `src/pages/catalogue.test.ts`.
- `frontend/package.json`: **not** changed; no new dependency.

**Tests and checks run** (in the worktree, Node 24.22.1):
- RED first: client/records suites failed on missing modules, then catalogue/header suites failed likewise, before the production code was written.
- `npm --prefix frontend test`: 5 files, 35/35 passed.
- `npm --prefix frontend run lint`: clean (ESLint with 0 warnings, Prettier).
- `npm --prefix frontend run typecheck` and `npm --prefix frontend run build`: clean; `dist/` has the three pages plus the shared CSS.
- Manual check: `docker compose -p vinyl-shop-24 up --build -d --wait` (isolated project name so it cannot clash with other sessions; throwaway `.env` from `.env.example`, removed afterwards; stack taken down). Results in the browser pane at `http://localhost:8080`:
  - `/?page=2` shows 20 records, "66 records", and "Page 2 of 4".
  - "Next page" goes to `/?page=3` (London Calling first); a reload stays on page 3, and Back returns to `/?page=2`.
  - `/?page=4` has no Next link.
  - `/?page=9` shows "Page 9 does not exist. The catalogue has 4 pages." and a link to the last page.
  - `/?page=abc` shows page 1.
  - `/cart.html` shows the header with `aria-current` on Cart.
  - At 320px there is no horizontal overflow, and the console has no errors.
- Not run: the error state in a real browser (it needs the API down while the static pages are still served). It is covered by unit tests (`errorView`, `ApiError` mapping). axe/Lighthouse are out of scope for v1 (CONSTRAINTS.md).

**Skills used** (invoked with the Skill tool):
- test-driven-development: every suite was written and seen failing (missing modules) before `client.ts`, `records.ts`, `catalogue-view.ts` and `header.ts` existed.
- incremental-implementation: slice 1 was the API client (tests, code, green); slice 2 was the view logic and header (tests, code, green); then the DOM entry, lint and build, then the browser check.
- frontend-ui-engineering: loading, empty, out-of-range and error states; token-based CSS; the 320px check.
- fixing-accessibility: native elements only; labelled `<nav>`s; `aria-current`; `role="status"`/`aria-busy` and `role="alert"`; a real `<button>` for retry; visible focus. `data-testid` is used only on the price.
- api-and-interface-design: types mirror the server DTOs; there is one error type for every endpoint; `fetchFn` is injectable so Pact (Task 28) runs the same code.

**Decisions** (for the reviewer to confirm):
- Rendering logic is tested as pure view models, not as DOM. `vitest.config.ts` is `environment: 'node'` on purpose ("unit tests cover logic, not the DOM"), and adding jsdom would change the shared `package.json` and the config. The DOM wiring is left to the browser check and Playwright (Tasks 31-32).
- Prices are shown as `€` plus the API string (`€19.90`), never parsed into a number. The plan names no currency; the euro is assumed (Spanish catalogue). If another symbol or format is wanted, only one line in `toCard` changes.
- Invalid `?page=` values (`0`, negatives, non-digits, decimals, leading spaces, anything above 2^31, the largest the API's int32 `page` accepts after the shift) fall back to page 1 instead of producing a 400.
- A page past the last one (the API answers 200 with empty `content`) gets its own state with a link to the last page, rather than showing "no records".
- A missing Previous or Next link is left out rather than rendered disabled.
- The skip link was considered and dropped: the header has three links, and the hosts of `cart.html` and `record.html` are not owned here.

**Documentation.** No doc change needed: no new command (`npm test`, `lint` and `build` are already in CLAUDE.md), and `docs/api-conventions.md` already describes the one-based/zero-based mapping and the `textContent` rule this task implements.

**Remaining issues.** None blocking. Follow-ups that belong to later tasks: Pact tests for `listRecords` (28), and the cart count in the header (27).

**Delivery.** Branch `feat/24-catalogue-page`; PR https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/40.
