# Task 31: Playwright project setup

**Priority:** MEDIUM

[tag:phase-1] [tag:e2e] [tag:M]

**Description:** Playwright + TypeScript project in `e2e/` with the conventions every UI test follows: POM, custom fixtures, setup through the API, tags, traces/video only on failure, and the first `@smoke` golden path.

**Acceptance criteria:**
- [ ] Config: base URL from env, parallel, retries only in CI (to detect flaky tests), trace/video `retain-on-failure`, HTML report; every option commented.
- [ ] Page objects for catalogue, detail and cart; fixture that creates a cart through the API and puts its id in localStorage before the page loads.
- [ ] `@smoke` golden path: search → filter → add 2 records → change quantity → correct total.
- [ ] No `waitForTimeout`; role/test-id selectors only.
- [ ] Node version taken from the project's `.nvmrc` (Task 06); `dependabot.yml` gets an npm entry for `/e2e`.

**Verification:**
- [ ] With the Compose stack up: `npx playwright test --grep @smoke` (in `e2e/`) passes.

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
