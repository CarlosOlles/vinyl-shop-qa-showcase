# Task 36: Allure report on GitHub Pages

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:human] [tag:M]

**Description:** One Allure report combining JUnit results (app + api-tests) and `allure-playwright`, with history and trends, published to GitHub Pages by the nightly.

**Acceptance criteria:**
- [ ] The owner enables GitHub Pages with "GitHub Actions" as the source (a repository setting, outward-facing: confirmed before it is changed).
- [ ] Allure results produced by every layer; categories configured to separate product failures from test failures.
- [ ] History carried between runs; report published to Pages.
- [ ] Playwright's native HTML report still uploaded as an artifact.

**Verification:**
- [ ] After a nightly run the Pages URL shows the report with history.

**Dependencies:** 35

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `app/build.gradle.kts`, `api-tests/build.gradle.kts`
- `e2e/playwright.config.ts`
- `allure/categories.json`
- GitHub settings (Pages)

**Estimated scope:** Medium
