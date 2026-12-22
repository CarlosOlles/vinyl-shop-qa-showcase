## Review (round 2): APPROVED

Reviewed at `c679ca5` (PR #57), up to date with `main` (`09ea5cf`). No blocking findings.

- The round 1 finding is fixed: `testDir` has a comment giving the reason, so every option in `playwright.config.ts` is now commented and all acceptance criteria are met.
- The diff since `743a02d` is that comment and this card, nothing else.
- `npm run lint` and `npm run typecheck`: clean. `npx playwright test --list`: 2 tests found.
- The browser tests were not run again, because only a comment changed. The round 1 results stand: 40 of 40 over repeated parallel runs, and the golden path fails on a wrong total.
- Still open, optional: nothing checks that every test has a tag (Task 32 or 34).

**Skills used:** code-review-and-quality (preloaded); test-driven-development and source-driven-development in round 1.

---

## Review (round 1): CHANGES_REQUESTED

Reviewed at `743a02d` (PR #57), up to date with `main` (`09ea5cf`). One required change, one line. Everything else passes.

**Required**

1. `e2e/playwright.config.ts:15`: `testDir: './tests'` has no comment. The acceptance criterion says "every option commented" (also CONSTRAINTS.md, F8), and its box is ticked. It is the only option without one. Add a short reason, for example that only `tests/` is searched for specs, so `pages/` and `fixtures/` are never collected as tests.

**Optional (does not block)**

- The README rule "every test has a tag" is not checked by anything. An untagged test would run in neither the PR suite nor the nightly. Task 32 or 34 could add a check.

**Acceptance criteria**

| Criterion | Result |
|---|---|
| Base URL from env, parallel, CI-only retries, trace/video on failure, HTML report | Met. With `CI=true` a failure is retried once; locally it is not. An empty `E2E_BASE_URL` falls back to the default. |
| Every option commented | **Not met**: `testDir` |
| Page objects; cart fixture through the API, id stored before the page loads | Met |
| `@smoke` golden path | Met |
| No `waitForTimeout`; role/test-id selectors | Met, and enforced by the lint |

**What I ran** (own Compose stack `vinyl-shop-31`, port 8131, removed afterwards)

- `npx playwright test --grep @smoke`: 1 of 1 passed.
- `npx playwright test --repeat-each=20 --workers=6`: 40 of 40 passed, no traces or videos left behind.
- Wrong total: a proxy in front of the app changed the cart total from 106.70 to 106.71. The golden path failed at `golden-path.spec.ts:65` (expected €106.70, received €106.71) and kept its trace and video.
- Wrong localStorage key in the fixture: the `@regression` test failed. Reverted.
- `npm run typecheck`, `npm run lint`: clean. `npm audit`: 0 vulnerabilities.
- A throwaway spec with `waitForTimeout`, `.skip`, `.only`, a CSS locator and a missing `await`: the lint reported an error for each one.
- `pr-gate` is green on `743a02d`. I did not run `./gradlew build` locally; CI did.

**Other checks**

- Scope: only owned paths changed. No secrets.
- Docs: `e2e/README.md`, `CLAUDE.md` and the `dependabot.yml` comment match the behaviour.
- API use: `setStorageState` (added in 1.59, installed 1.66.1), `retain-on-failure` and `baseURL` checked on playwright.dev.
- Worker's skill record: present, with evidence, and covers the change type.

**Skills used:** code-review-and-quality (preloaded), test-driven-development, source-driven-development.

---

# Task 31: Playwright project setup

**Priority:** MEDIUM

[tag:phase-1] [tag:e2e] [tag:M]

**Description:** Playwright + TypeScript project in `e2e/` with the conventions every UI test follows: POM, custom fixtures, setup through the API, tags, traces/video only on failure, and the first `@smoke` golden path.

**Acceptance criteria:**
- [x] Config: base URL from env, parallel, retries only in CI (to detect flaky tests), trace/video `retain-on-failure`, HTML report; every option commented.
- [x] Page objects for catalogue, detail and cart; fixture that creates a cart through the API and puts its id in localStorage before the page loads.
- [x] `@smoke` golden path: search → filter → add 2 records → change quantity → correct total.
- [x] No `waitForTimeout`; role/test-id selectors only.
- [x] Node version taken from the project's `.nvmrc` (Task 06); `dependabot.yml` gets an npm entry for `/e2e`.

**Verification:**
- [x] With the Compose stack up: `npx playwright test --grep @smoke` (in `e2e/`) passes.

**Dependencies:** 08, 27, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/playwright.config.ts`
- `e2e/package.json`
- `e2e/pages/*.ts`
- `e2e/fixtures/index.ts`
- `e2e/tests/golden-path.spec.ts`
- `.github/dependabot.yml`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**Summary:** `e2e/` is a Playwright 1.66.1 + TypeScript project with page objects, fixtures, setup through the API, and two tests: the `@smoke` golden path and one `@regression` test that proves the cart fixture works.

**Files changed:** `e2e/**` (new), `.github/dependabot.yml` (the `/e2e` entry already existed; only its outdated comment changed), `CLAUDE.md` (new e2e commands). `.gitignore` already covered the Playwright output.

**Tests** (own Compose stack, port 8131, removed afterwards):
- `npx playwright test --grep @smoke`: 1 passed of 1.
- `npx playwright test`: 2 passed of 2. With `--repeat-each=5`, 6 workers: 10 of 10.
- `npm run typecheck` and `npm run lint`: clean.
- The golden path can fail: with the total changed to €106.71 it fails with "Expected €106.71, Received €106.70" and keeps the trace and video; a passing run keeps neither. Reverted.
- The fixture test fails when the localStorage key is wrong. Reverted.
- The lint rejects `waitForTimeout`, a CSS locator and a missing `await` (tried in a throwaway file).
- `./gradlew build` was not run: nothing in the Gradle modules or the frontend changed. The PR pipeline runs it.

**Skills used:**
- test-driven-development: both specs written and seen failing before the page objects and `seedCart` existed.
- incremental-implementation: config and golden path first, then the fixture, then docs.
- source-driven-development: config options, fixtures, tags, `setStorageState` and `filter({ has })` checked on playwright.dev; ESLint rules on the plugin's page.
- debugging-and-error-recovery: both tests timed out finding a card. Cause: the locator inside `filter({ has })` must be relative to the list item, and it started from the section. Fixed in `RecordCard` and `CartLine`.

Considered and not invoked: anthropic-skills:built-in-browser (the markup was clear from the source).

**Decisions:**
- `seedCart` uses `context.setStorageState`, not `addInitScript`: it writes the id once. An init script would write it again on every page load and hide a shop that loses the id.
- One retry in CI. A flaky test does not fail the run (`failOnFlakyTests` is off): it is reported and gets an issue, as CONSTRAINTS.md says.
- Chromium only. No `webServer`: the tests need a running app, as the API tests do. The variable is `E2E_BASE_URL`.
- `eslint-plugin-playwright` added, as CONSTRAINTS.md F3 proposed for this task. The F3 row still says "Proposed"; only the owner edits that file.
- The Node version stays pinned only in `frontend/.nvmrc`; `e2e/package.json` requires major 24 in `engines`.

**For Task 32:**
- Import `test` and `expect` from `e2e/fixtures/index.ts`. Fixtures: `cataloguePage`, `recordPage`, `cartPage`, `seedCart([{ title, quantity }])` (call it before opening a page; returns the cart with its record ids).
- `CataloguePage`: `goto`, `search`, `filterBy({ yearFrom, yearTo, label, style, format })`, `recordTitles`, `results` (also holds the empty message), `record(title)` with `link`, `price`, `addToCart`, `status`. The form's controls are private: the "Back keeps the filters" case needs them exposed.
- `RecordPage`: `goto(id)`, `title`, `price`, `addToCart`, `status`. `CartPage`: `goto`, `recordTitles`, `total`, `content`, `line(title)` with `quantity`, `setQuantity`, `total`, `removeButton`, `link`. All three have `header.cartLink` and `header.catalogueLink`.
- **The "Try again" button (catalogue, record and cart pages) still has no test.** It is not covered here and is not on card 32's list; add a case there.
- `seeded-cart.spec.ts` covers opening the shop with a stored cart, not the reload and page changes of card 32.

**For Task 34:** the lint, typecheck and `@smoke` of `e2e/` do not run in CI yet. It needs `npx playwright install --with-deps chromium`.

**Documentation:** `e2e/README.md` (run, conventions) and `CLAUDE.md`.

**Remaining issues:** carts created by the tests stay in the database, because the API cannot delete a cart.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/57

## Handoff (round 2, backlog-worker)

**Answer to the review:** `testDir` now has a comment saying why only `tests/` is searched. Every other option in `playwright.config.ts` was checked and has one.

**Files changed:** `e2e/playwright.config.ts` (comment only).

**Tests:** `npm --prefix e2e run typecheck` and `run lint`: clean; `npx playwright test --list` still finds the 2 tests. The tests were not run again, because only a comment changed.

**Skills used:** constraint-driven-development: the config was checked option by option against CONSTRAINTS.md F8.

**Not done:** the optional check that every test has a tag, left for Task 32 or 34 as the review suggests.
