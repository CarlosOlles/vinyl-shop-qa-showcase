# Task 56: Improve the test reports landing page

**Priority:** LOW

[tag:phase-1] [tag:frontend] [tag:ci] [tag:M]

**Description:** Owner request (2026-12-23). The [entry page of the published report](https://carlosolles.github.io/vinyl-shop-qa-showcase/) is a title, a line about the run and two text links with a one-line description each: nothing shows what the reports look like, and the page is hard to scan. Redesign it so that each subpage, the Allure report (`allure/`) and the test pyramid (`pyramid/`), is presented with a screenshot, its name and a short description. The page is written by `toIndexPage()` in `allure/build-report.mjs`.

**Skills to use (required by the owner):** the frontend design skills must be invoked with the `Skill` tool before changing the page, not only listed, and recorded under "Skills used" with evidence.
- `frontend-design:frontend-design`: the visual direction, layout and typography.
- `frontend-ui-engineering`: the responsive, accessible implementation.
- `fixing-accessibility`: the check of the finished page.

**Acceptance criteria:**
- [x] The page shows one screenshot of each subpage, with useful content in view, next to its name and description. The screenshot and the name lead to the subpage.
- [x] The screenshots are taken from the report being built, so their numbers match the run named on the page. None is committed to the repository.
- [x] If a screenshot cannot be taken, the build shows a warning and the page keeps the text link: a missing image never stops the report from being published. The same holds for a local build without a browser.
- [x] Without a pyramid page, its entry still says "not available for this run", with no link and no broken image.
- [x] The commit, the date and the link to the pipeline run stay on the page.
- [x] It is readable on a phone (320 px, no horizontal scroll) and on a desktop, in the light and dark themes, and keeps the colours of the shop.
- [x] Every image has alternative text and reserves its space (width and height set), so the page does not move while loading. Links work with the keyboard, with a visible focus.
- [x] The page still has no script and loads nothing from another site.

**Verification:**
- [x] The unit tests of `toIndexPage()` cover the page with screenshots, without them and without a pyramid, and the new ones failed before the change. `npm --prefix allure test` passes.
- [ ] `npm --prefix allure run build` writes a page whose links and images all work, seen in a browser at 320 px and 1280 px in both themes. Screenshots of it are in the pull request. (Checked in the browser; the screenshots in the pull request are missing, see "Remaining".)
- [x] A nightly started by hand on the branch passes, and its artifact `test-report` has the new page with both images.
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

---

## Handoff (round 1, 2026-12-23)

PR: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/88

**Summary.** The entry page shows each report with its name, a screenshot and a description. The name and the screenshot are one link, so each report is one stop for the keyboard. The screenshot looks like a record sleeve with the record behind it, in the colours of the shop. There is a light and a dark image of each report, chosen with `<picture>`.

**Files changed.**
- `allure/screenshots.mjs` (new) and its test: takes the images with the Playwright of `e2e/`, which it loads only when needed.
- `allure/build-report.mjs` and its test: the new page.
- `.github/workflows/nightly.yml`, job `test-report`: installs Playwright and Chromium, with the cache key of the job `e2e`. These steps have `continue-on-error` and their own time limits; the limit of the job goes from 10 to 15 minutes to leave room for them.
- `allure/README.md`, `docs/ai-assisted-development.md` (`frontend-design` in the table), `CLAUDE.md` (the build command).

**Tests and results.**
- `npm --prefix allure test`: 23 of 23. Before the change, 4 tests of `toIndexPage()` and all of `screenshots.test.mjs` failed.
- `npm --prefix allure run build` in a copy of the repository with the results of nightly 51294499773:

| Case | Result |
|---|---|
| Normal | Four images, no warning |
| A failed test | Allure scrolled down to the failure and hid the result of the run. Fixed: the script scrolls back up first |
| A suite in no layer | "This page is not available for this run.", no link and no image for the pyramid |
| No Chromium, or no `e2e/node_modules` | One warning, exit code 0, text links |

- The page in Chromium at 320 and 1280 px, light and dark: no horizontal scroll, images loaded, both links open their report, a 3 px focus outline on every link, no script, no request to another site. The only 404 is `allure/widgets/metrics.json`, which Allure asks for itself and the published report already had.
- Nightly on the branch, [run 51320026294](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51320026294): every job passed, and `publish-report` was skipped because it was not `main`. Its artifact `test-report` has the four images, and the page passed the same browser checks. The three new steps took 13 seconds.

**Skills used.**
- `frontend-design:frontend-design`: the visual direction. The record sleeve is the only decoration; no cards, shadows or capital labels. Critique from screenshots led to a one-line run description on desktop.
- `frontend-ui-engineering`: one column on a phone and two on a desktop, the shop's colours, checks at 320 and 1280 px.
- `fixing-accessibility`: check of the finished page: names of the links, heading levels, alternative texts, focus, `prefers-reduced-motion`.
- `test-driven-development`: tests written and seen failing before the code.
- `incremental-implementation`: page and script first, then the failure cases, then the pipeline.
- `source-driven-development`: `route.fulfill`, `networkidle` and browser installation checked in the Playwright documentation; the `animations` option of `screenshot` in the types of the installed version.
- `ci-cd-and-automation`: browser cache reused, steps that cannot stop the report.
- Skipped: `dataviz` and `documentation-and-adrs`, because there is no chart and the documentation changes are small.

**Decisions.**
- The Playwright of `e2e/` is reused instead of adding one to `allure/`: one version and one cached browser.
- The browser reads the files through `page.route`, without a web server. Requests to other sites get a 404.
- The scroll fix has no unit test: the fake browser has no layout. It was checked with a real browser.

**Remaining.**
- The screenshots of the page are not in the pull request. `gh` cannot upload images, and committing them was not an option. They can be added by hand, or seen in the artifact `test-report`.
- After the merge: check the published page (orchestrator or owner).

---

## Review report (round 1, 2026-12-23): APPROVED

Reviewed `cf69311`. The nightly artifact was built from `c50a091`, which differs from it only in the task card.

**Findings.** None is blocking.
- **Optional:** `fileFor()` in `allure/screenshots.mjs` decodes the path before joining it, so `/..%2fx` resolves to a file outside the site. The practical risk is low: the only pages loaded are the report just built, the route answers every other site with a 404, and Allure already runs in Node in the same job. Checking that the resolved path stays under `site` would close it.
- **Optional:** the screenshots of the page are still missing from the pull request, and the published page can only be checked after the merge. Both boxes are open and recorded as such.

**Checks run.**
- `npm --prefix allure test`: 23 of 23.
- Seven mutations in a scratch copy, each caught by at least one test: the pyramid condition, the missing screenshot, the dark image, the removal of half a pair, the origin check, the one-line warning, closing the browser.
- Artifact `test-report` of [nightly 51320026294](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51320026294) (every job passed, `publish-report` skipped), opened in Chromium at 320 and 1280 px, light and dark: no horizontal scroll; the image of the right theme, 1000 x 750 as declared; clicking each image opens its report; a 3 px focus outline on the four links; no script; no request to another site. The only missing file is `allure/widgets/metrics.json`, as the handoff says. The images name the commit and the totals of that run.
- Failures, with the real script: no Chromium and no `e2e` packages each give one warning, an empty list and exit code 0. The browser killed or closed at 11 moments between 60 and 2500 ms (22 runs) never stopped the script, and a report already captured was kept.
- Not repeated: the build with a failed test (the scroll fix) and the full build without a pyramid page. The second is covered by a unit test.
- Pipeline: the three new steps have `continue-on-error` and add up to 7 minutes at most, inside the job's 15. Same cache key as `e2e`. No new permission or secret.
- Documentation: `allure/README.md`, `CLAUDE.md` and `docs/ai-assisted-development.md` match the behaviour. The changes stay inside the owned paths.

**Skill record of the worker.** Present, with evidence for each skill, including the three the owner required.

**Skills invoked in this review.** `fixing-accessibility`, `test-driven-development`, `security-and-hardening`, `source-driven-development` (Playwright `route.fulfill`, GitHub `continue-on-error` and `timeout-minutes`), `ci-cd-and-automation`; `code-review-and-quality` was preloaded.
