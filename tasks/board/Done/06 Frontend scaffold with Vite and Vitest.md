# Task 06: Frontend scaffold with Vite and Vitest

**Priority:** HIGH

[tag:phase-0] [tag:M]

**Description:** Framework-free HTML + TypeScript frontend in `frontend/` built with Vite in vanilla mode (decision D1) as a multi-page app (D10), with strict TypeScript, linting and Vitest ready for unit tests and, as a separate suite, Pact consumer tests (D11).

**Acceptance criteria:**
- [x] Vite vanilla-ts project configured as a multi-page build with three entry pages: `index.html` (catalogue), `record.html` (detail) and `cart.html` (cart), each a placeholder for now; shared code in `src/` modules.
- [x] `tsconfig` in strict mode; `src/api/` folder created as the only place that talks to the backend.
- [x] Two separate test scripts: `npm test` runs unit tests and excludes `**/*.pact.test.ts`; `npm run test:pact` runs only `**/*.pact.test.ts` (no tests yet, must not fail when empty). One passing unit test.
- [x] ESLint + Prettier configured.
- [x] Dev server proxies `/api` to `localhost:8080` so no CORS is needed.
- [x] Node version pinned (`.nvmrc` and `engines`).
- [x] `CLAUDE.md` "Commands" lists the frontend commands.

**Verification:**
- [x] Tests pass: `npm --prefix frontend test`
- [x] `npm --prefix frontend run test:pact` exits 0 with no tests.
- [x] Build succeeds and emits the three pages: `npm --prefix frontend run build` → `frontend/dist/{index,record,cart}.html`.
- [x] Lint passes: `npm --prefix frontend run lint`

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

## Handoff (round 1)

**Summary:** Vite 8 vanilla-ts multi-page scaffold in `frontend/` with three placeholder pages (`index.html`, `record.html`, `cart.html`), each with its own entry in `src/pages/` and shared code in `src/shared/page.ts`. `src/api/http.ts` is the API client base (`API_BASE`, `apiUrl()`), the only place that will talk to the backend. Strict TypeScript, ESLint (typescript-eslint `strictTypeChecked`) plus Prettier, Vitest 5 with two projects (`unit`, `pact`), dev-server proxy `/api` → `http://localhost:8080`, Node 24 pinned via `.nvmrc` and `engines`.

**Files changed:**
- `frontend/package.json`, `frontend/package-lock.json`, `frontend/.nvmrc`
- `frontend/tsconfig.json`, `frontend/vite.config.ts`, `frontend/vitest.config.ts`
- `frontend/eslint.config.js`, `frontend/.prettierrc.json`, `frontend/.prettierignore`
- `frontend/index.html`, `frontend/record.html`, `frontend/cart.html`
- `frontend/src/api/http.ts`, `frontend/src/api/http.test.ts`, `frontend/src/shared/page.ts`, `frontend/src/pages/{catalogue,record,cart}.ts`
- `CLAUDE.md` (Commands section only)

**Tests and results (all run locally, Node 24.22.1, npm 12.2.1):**
- `npm --prefix frontend ci`: OK, 0 vulnerabilities.
- `npm --prefix frontend test`: 1 file, 3/3 passed.
- `npm --prefix frontend run test:pact`: exit 0 with no tests (`--passWithNoTests`).
- Suite separation proven with a throwaway `src/api/probe.pact.test.ts` (deleted afterwards): `npm test` still ran only the 3 unit tests; `test:pact` ran only the probe.
- `npm --prefix frontend run build`: `tsc --noEmit` + `vite build` OK; emits `frontend/dist/{index,record,cart}.html`.
- `npm --prefix frontend run lint`: ESLint clean, Prettier check clean.
- Proxy: a scratch script started the Vite dev server programmatically with `vite.config.ts` and a fake backend on 8080; `GET /api/records?page=1` on the dev server returned the backend's JSON (`{"seen":"/api/records?page=1"}`).

**Skills used:** source-driven-development (versions and peer ranges checked against the npm registry; Vite/Vitest/typescript-eslint APIs checked against current packages: `build.rolldownOptions`, `test.projects` with `extends: true`, ESLint `defineConfig` instead of the deprecated `tseslint.config`).

**Decisions:**
- TypeScript pinned to 6.0.3, not the latest 7.0.2: typescript-eslint 8.76 declares `typescript >=4.8.4 <6.1.0`. Bump when typescript-eslint supports 7.
- One Vitest config with two projects (`unit`, `pact`) rather than two config files; scripts pick the project with `--project`.
- Vitest environment `node` (no jsdom): unit tests cover logic; DOM behaviour belongs to Playwright. A later task can add jsdom per test if needed.
- One `tsconfig.json` with `vite/client` and `node` types (the Node types are only needed by the config files). Trade-off documented in the file.
- `lint` runs ESLint and `prettier --check`; `format` rewrites. Pacts are excluded from Prettier so regenerating them stays byte-stable (D11).
- Dependencies pinned to exact versions (Dependabot from Task 11 bumps them).
- `.gitignore` already covered `node_modules/`, `dist/`, `coverage/`, `.vite/`, `*.tsbuildinfo`; no change needed.

**Documentation:** `CLAUDE.md` Commands lists the frontend commands. Config files carry headers explaining why (D1, D10, D11, ADR 0003/0004/0005). No README change (not owned; README is shared).

**Remaining issues:** none. Note for Task 07: the build output is `frontend/dist/`.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/6

## Review (round 1): APPROVED

**Reviewer verification (Node 24.22.1, npm 12.2.1, run in the task worktree):**
- `npm --prefix frontend ci`: OK; `npm audit`: 0 vulnerabilities.
- `npm --prefix frontend test`: 3/3 passed (1 file).
- `npm --prefix frontend run test:pact`: exit 0 with no tests.
- `npm --prefix frontend run build`: `tsc --noEmit` + `vite build` OK; `frontend/dist/` contains `index.html`, `record.html`, `cart.html`.
- `npm --prefix frontend run lint`: ESLint and Prettier check clean.
- Suite separation, re-checked with a throwaway `src/api/probe.pact.test.ts` (deleted afterwards): `npm test` still ran only the 3 unit tests; `test:pact` ran only the probe (1/1).
- Mutation check: removing the `!` in `apiUrl`'s guard turns all 3 unit tests red, so the tests do catch a regression. File restored.

**TypeScript pin claim checked against the npm registry:** `typescript-eslint@8.76.0` (current `latest`) and `@typescript-eslint/typescript-estree@8.76.0` declare peer `typescript: >=4.8.4 <6.1.0`, and `typescript` `latest` is 7.0.2. Pinning 6.0.3 is correct; the decision is recorded in the handoff. Other peers/engines are consistent: vitest 5.1.2 accepts vite ^8 and @types/node >=24; vite 8.4.4 and eslint 10.17.0 accept Node 24.

**Acceptance criteria:** all met. Three entry pages with shared modules in `src/shared/`; strict tsconfig with extra safety flags; `src/api/` is the API layer; two Vitest projects with separate scripts; ESLint (`strictTypeChecked`) plus Prettier; `/api` proxy to `localhost:8080`; Node pinned in `.nvmrc` and `engines`; CLAUDE.md Commands updated (Commands section only).

**Scope:** `git diff --name-only main...HEAD` lists only `frontend/**`, `CLAUDE.md` (Commands section only) and the 06 card. Nothing in `app/**`, `gradle/**` or `README.md`.

**Docs:** Config files have headers explaining the choices, with links to D1/D10/D11 and ADR 0003/0004/0005. `pacts/` is ignored by Prettier and ESLint, which matches D11 (`frontend/pacts/`). The handoff is accurate. Leaving README unchanged is fine: it is not an owned path.

**Findings (none blocking):**
- Nit: one tsconfig with `node` types lets `src/` use Node-only globals without a compile error. This trade-off is documented in the file. A later task could split it into `tsconfig.app.json` and `tsconfig.node.json`, as the Vite template does.
- FYI: `vitest.config.ts` merges `vite.config.ts`, so the 8080 proxy is also present in test runs. It has no effect because tests do not start a server.
- FYI for Task 07: build output is `frontend/dist/`.

**Verdict:** APPROVED.
