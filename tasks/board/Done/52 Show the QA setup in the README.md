## Review, round 1: CHANGES_REQUESTED

Reviewed at `f7c3bee`. The page is a clear improvement, but three statements in `README.md` are not true, and this is a public portfolio. All three are small text fixes; the images can stay.

**Required**

1. **"One Allure report has every test of every layer, with its steps"** ("Reporting"). Only the UI E2E tests have steps. In the report published by nightly 51289711063, 15 of the 626 cases have them, all UI E2E; the other 611 have none. `allure/README.md` says that the steps of the frontend tests are removed on purpose, and no Java test records steps. Suggested: "One Allure report has every test of every layer, with its duration and its history over the last nightly runs. The UI E2E tests also show their steps."
2. **"Integration: Spring Boot tests with real PostgreSQL in Testcontainers"** (table of layers). The web slices (`@WebMvcTest`, 53 of the 151 integration tests) mock the service and use no database, as `docs/test-strategy.md` says. Suggested: "Spring Boot tests: services and queries with real PostgreSQL in Testcontainers, controllers with MockMvc".
3. **"everything on this page work today"** (status note). Further down, the page still speaks of the deployment as if it existed: "the same one CI and the deployment run" and "same major version as production (Neon)". Those lines are older than this change, but the new note now vouches for them, and says in the next sentence that deployment is still to come. Say in both that it is planned, for example "the deployment will run".

**Also for round 2 (not blocking alone)**

- The handoff has no "Skills used" section, which every handoff needs. Add it with the evidence.

**Checked and correct**

- Images: all five seen at full size. No private data: only the public GitHub name and avatar, public branch names and commits. The PNG files have no metadata chunks. Each alternative text matches its image, numbers and durations included.
- Links: every relative link and image exists, and every external link answers 200.
- Numbers: 626 cases and the tests per layer match the published pyramid page. 45 scenarios match `docs/traceability.md`.
- Pipelines: job order, `pr-gate` as the required check with no bypass (read from the active ruleset), parallel nightly jobs, and report and Slack message also after failed tests, all match `pr.yml`, `nightly.yml` and the ruleset.
- Quality gates: 80% lines in backend and frontend, 70% branches, 80% mutants in `domain` and `service`, skipped tests, API contract and vulnerabilities match the build files and `CONSTRAINTS.md`.
- API E2E: every request to `/api` in `CartApiTest` and `CatalogueApiTest` uses `OpenApiValidation.requestSpec()`.
- Only the owned paths changed. No code changed, so no test suite was run locally; the pull request pipeline was still running at the time of this review.

**Skills used in the review:** `code-review-and-quality`, `documentation-and-adrs`.

# Task 52: Show the QA setup in the README

**Priority:** MEDIUM

[tag:phase-1] [tag:docs] [tag:S]

**Description:** Owner request (2026-12-23). The project exists to show QA skills, but the README said that most of it did not exist yet and showed nothing. Open it with screenshots of the published report and of the pipelines, so that a visitor sees the test pyramid and the CI/CD without running anything.

**Acceptance criteria:**
- [x] Screenshots of the public report (pyramid, Allure overview, one test with its steps) and of the pipelines in GitHub Actions (pull request and nightly), with useful content in view.
- [x] The README explains the pyramid, the pipelines, the quality gates and the reporting, and links to the live pages.
- [x] Every image has alternative text, and the date of the screenshots is stated, because the numbers will change.
- [x] The outdated "work in progress" note is replaced by the real status.

**Verification:**
- [x] Every relative link and image in the README exists; the external links answer.
- [x] The README is readable on GitHub, seen in the branch of the pull request.

**Dependencies:** 36, 37

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`

**Estimated scope:** Small

## Handoff (round 1)

Done by the orchestrator directly, at the owner's request.

- **Sources:** nightly [51289711063](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063) and the site it published; pull request run [51281697492](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51281697492). Taken signed out, with Playwright, at double resolution and in the light theme.
- **Not included:** the Slack message. The owner asked for the two websites.
- **To renew the images:** take them again when the pipelines or the pyramid change noticeably. No script is kept, because the numbers in the live report are always current.

## Handoff (round 2)

- **Steps:** the README now says that only the UI E2E tests show their steps.
- **Integration row:** real PostgreSQL for services and queries, MockMvc for controllers.
- **Deployment:** both lines now say that it is planned.

**Skills used**

- documentation-and-adrs: invoked for round 2, not for round 1. Its prose review was applied to the four corrected lines: each was compared with `docs/test-strategy.md`, `allure/README.md` and the plan, and no qualifier was lost.

## Review, round 2: APPROVED

Reviewed at `6bb857a`, up to date with `main` (`a856a7b`). No findings left.

- The three statements of round 1 are corrected and now match the published report, `docs/test-strategy.md` and the plan. The images have not changed.
- The whole README was read again for claims that are not true, and none was found. New checks: the merge settings, secret scanning and push protection match the repository settings read from GitHub, and the ADR and triage guide links lead to what the text promises.
- The handoff now has "Skills used". It says openly that no skill was invoked in round 1; the gap that left was corrected in this round.
- Only the owned paths changed. No code changed, so no test suite was run locally: `pr-gate` must be green on the final commit before the merge.

**Skills used in the review:** `code-review-and-quality`, `documentation-and-adrs` (both invoked in round 1, applied again here).
