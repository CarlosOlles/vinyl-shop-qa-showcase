# Task 06: Frontend scaffold with Vite and Vitest

**Priority:** HIGH

[tag:phase-0] [tag:M]

**Description:** Framework-free HTML + TypeScript frontend in `frontend/` built with Vite in vanilla mode (decision D1) as a multi-page app (D10), with strict TypeScript, linting and Vitest ready for unit tests and, as a separate suite, Pact consumer tests (D11).

**Acceptance criteria:**
- [ ] Vite vanilla-ts project configured as a multi-page build with three entry pages: `index.html` (catalogue), `record.html` (detail) and `cart.html` (cart), each a placeholder for now; shared code in `src/` modules.
- [ ] `tsconfig` in strict mode; `src/api/` folder created as the only place that talks to the backend.
- [ ] Two separate test scripts: `npm test` runs unit tests and excludes `**/*.pact.test.ts`; `npm run test:pact` runs only `**/*.pact.test.ts` (no tests yet, must not fail when empty). One passing unit test.
- [ ] ESLint + Prettier configured.
- [ ] Dev server proxies `/api` to `localhost:8080` so no CORS is needed.
- [ ] Node version pinned (`.nvmrc` and `engines`).
- [ ] `CLAUDE.md` "Commands" lists the frontend commands.

**Verification:**
- [ ] Tests pass: `npm --prefix frontend test`
- [ ] `npm --prefix frontend run test:pact` exits 0 with no tests.
- [ ] Build succeeds and emits the three pages: `npm --prefix frontend run build` → `frontend/dist/{index,record,cart}.html`.
- [ ] Lint passes: `npm --prefix frontend run lint`

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/package.json`
- `frontend/vite.config.ts`, `frontend/vitest.config.ts`
- `frontend/tsconfig.json`
- `frontend/index.html`, `frontend/record.html`, `frontend/cart.html`
- `frontend/src/main.ts`, `frontend/src/*.test.ts`
- `CLAUDE.md`

**Estimated scope:** Medium
