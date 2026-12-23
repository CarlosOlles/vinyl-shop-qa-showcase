# Task 56: Improve the test reports landing page

**Priority:** LOW

[tag:phase-1] [tag:frontend] [tag:ci] [tag:M]

**Description:** Owner request (2026-12-23). The [entry page of the published report](https://carlosolles.github.io/vinyl-shop-qa-showcase/) is a title, a line about the run and two text links with a one-line description each: nothing shows what the reports look like, and the page is hard to scan. Redesign it so that each subpage, the Allure report (`allure/`) and the test pyramid (`pyramid/`), is presented with a screenshot, its name and a short description. The page is written by `toIndexPage()` in `allure/build-report.mjs`.

**Skills to use (required by the owner):** the frontend design skills must be invoked with the `Skill` tool before changing the page, not only listed, and recorded under "Skills used" with evidence.
- `frontend-design:frontend-design`: the visual direction, layout and typography.
- `frontend-ui-engineering`: the responsive, accessible implementation.
- `fixing-accessibility`: the check of the finished page.

**Acceptance criteria:**
- [ ] The page shows one screenshot of each subpage, with useful content in view, next to its name and description. The screenshot and the name lead to the subpage.
- [ ] The screenshots are taken from the report being built, so their numbers match the run named on the page. None is committed to the repository.
- [ ] If a screenshot cannot be taken, the build shows a warning and the page keeps the text link: a missing image never stops the report from being published. The same holds for a local build without a browser.
- [ ] Without a pyramid page, its entry still says "not available for this run", with no link and no broken image.
- [ ] The commit, the date and the link to the pipeline run stay on the page.
- [ ] It is readable on a phone (320 px, no horizontal scroll) and on a desktop, in the light and dark themes, and keeps the colours of the shop.
- [ ] Every image has alternative text and reserves its space (width and height set), so the page does not move while loading. Links work with the keyboard, with a visible focus.
- [ ] The page still has no script and loads nothing from another site.

**Verification:**
- [ ] The unit tests of `toIndexPage()` cover the page with screenshots, without them and without a pyramid, and the new ones failed before the change. `npm --prefix allure test` passes.
- [ ] `npm --prefix allure run build` writes a page whose links and images all work, seen in a browser at 320 px and 1280 px in both themes. Screenshots of it are in the pull request.
- [ ] A nightly started by hand on the branch passes, and its artifact `test-report` has the new page with both images.
- [ ] After the merge, the published page shows the screenshots of the latest nightly on `main` (checked by the orchestrator or the owner, because it cannot be seen before).

**Dependencies:** 36, 43

**Parent:** None

**Children:** None

**Files likely touched:**
- `allure/build-report.mjs`, `allure/build-report.test.mjs`, `allure/README.md`
- `allure/package.json` and its lock file, only if the browser library is added there instead of reusing the Playwright of `e2e/`
- `.github/workflows/nightly.yml` (the job `test-report` has no browser today; the job `e2e` already installs and caches Chromium)
- `docs/ai-assisted-development.md` (`frontend-design` is not in its table of skills)

**Out of scope:** the design of the Allure report and of the pyramid page.

**Estimated scope:** Medium
