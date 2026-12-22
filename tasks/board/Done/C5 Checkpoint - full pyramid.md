# Checkpoint C5: Full pyramid (after Tasks 28–33 and 47)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms every test layer exists and meets the quality bar before it is wired into CI. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 34 and 38 depend on it.

**Acceptance criteria:**
- [x] Contract, API E2E and UI E2E suites pass locally against the Compose stack.
- [x] PIT and coverage meet the `CONSTRAINTS.md` thresholds.
- [x] No skipped tests, no `waitForTimeout`, every test file has its documentation header.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C4, 28, 29, 30, 31, 32, 33, 47

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

---

## Handoff (worker, round 1, 2026-12-22)

**Status:** every check on the card passes. Signed off by the owner on 2026-12-22 (see the end of the card). Four gaps were found, none in the tests' results; they are listed in section 5.

Everything below was run on branch `chore/C5-full-pyramid` at `b503124` (the tip of `main`), on Windows 11, Temurin 25.0.5.1, Docker engine 29.10.2. No command failed.

### 1. Test suites: all pass

| Command | Result |
|---|---|
| `./gradlew build --rerun-tasks` | BUILD SUCCESSFUL in 1m 59s, 18 tasks executed |
| `./gradlew contractTest --rerun-tasks` | BUILD SUCCESSFUL in 1m 2s, 8 tasks executed |
| `./gradlew :api-tests:apiSmokeTest` | 8 of 8 |
| `./gradlew :api-tests:apiRegressionTest` | 39 of 39 (includes the 8 smoke tests) |
| `npm --prefix e2e test` | 14 of 14 (1 `@smoke`, 13 `@regression`), no retries |
| `lint` and `typecheck` in `frontend/` and `e2e/` | all four exit 0 |

- **Stack:** the API and UI suites ran against the jar from the first command, started with `JAR_SOURCE=prebuilt docker compose up --build -d --wait` as the separate project `c5-check` (app on 18080, database on 15432, new volume).
- **The contract suite does not use the Compose stack.** By design, the consumer side uses Pact's mock server, and the provider side starts the app itself with a PostgreSQL container.
- **Pact:** the regenerated file is byte-identical to the committed one (`sha256sum`, and `git diff --exit-code frontend/pacts` exits 0). It has 14 interactions.
- **OpenAPI:** `openApiCheck` passed in the build, and the exported spec is byte-identical to `docs/openapi.yaml`.

### 2. Tests per layer

Executed cases, from the JUnit XML reports and Playwright's output. The `:app` tests are split by the Spring annotation each class uses.

| Layer | Cases | Failed or skipped |
|---|---|---|
| Backend unit (no Spring) | 108 | 0 |
| Backend web slice (`@WebMvcTest`) | 91 | 0 |
| Backend data slice (`@DataJpaTest`, PostgreSQL) | 96 | 0 |
| Backend full context (`@SpringBootTest`) | 40 | 0 |
| Frontend unit (Node) | 136 | 0 |
| Frontend unit with an emulated DOM | 36 | 0 |
| Contract: Pact consumer | 14 | 0 |
| Contract: Pact provider | 14 | 0 |
| Contract: OpenAPI export and comparison | 1 + 8 | 0 |
| API E2E | 27 | 0 |
| Checks of the API suite's own validator (`OpenApiValidationTest`, no network) | 12 | 0 |
| UI E2E (Playwright) | 14 | 0 |
| **Total** | **597** | **0** |

### 3. Coverage and mutation testing: above the thresholds

`./gradlew :app:jacocoTestCoverageVerification :app:pitest --rerun-tasks` (BUILD SUCCESSFUL in 1m 31s) and `npm --prefix frontend test -- --coverage`:

| Measure | Result | Threshold |
|---|---|---|
| Backend lines | 97.9% (279 of 285) | 80% |
| Backend branches | 87.5% (70 of 80) | 70% |
| Mutants killed in `domain` and `service` | 90% (70 of 78) | 80% |
| Frontend lines | 97.3% (534 of 549) | 80% |

- No mutant survived. The other 8 have no coverage: they are the plain getters already explained in `docs/test-strategy.md`.
- The thresholds in the build files equal those in `CONSTRAINTS.md`, which has not changed since Task 13.
- That each gate fails below its threshold was not tried again here; Tasks 33 and 47 recorded it.

### 4. The rest of `CONSTRAINTS.md`

| Rule | Result |
|---|---|
| F1 skipped tests | None in the reports. No skip, only, fixme or disable marker in the code, and no test file has ever been deleted. |
| F2 weakened checks | Thresholds unchanged. No test case was removed since C4. Assertions were not compared one by one. |
| F3 fixed waits | No `waitForTimeout`, `Thread.sleep`, `setTimeout` or similar. |
| F4 suppressions | No suppression or coverage-ignore comment. Nothing is excluded from coverage. PIT leaves out only the `*IntegrationTest` classes, as documented. |
| F5 unfinished work | No TODO, stub or empty `catch`. |
| F6 secrets | Secret scanning and push protection are on; 0 open alerts. |
| F7 headers | All 30 Java test classes, 19 Vitest files and 7 Playwright files state layer, risk, why this layer and what is real or mocked. All were read; one is out of date (section 5). |
| F8, F9 comments, lowest layer | The Gradle test setup, Vitest and Playwright configs explain their choices. Layer choice was judged from the headers, not case by case. |
| Types, lint, format | 0 errors, 0 warnings. |
| Flaky tests | No issue has the `flaky` label. One local run cannot prove there are none. |
| PR time | The last successful runs took 3 to 4 minutes (limit 15). They do not include the UI tests yet. |

**Not due yet:** the pact comparison, the vulnerability scan and the automatic skipped-test count in CI (Task 34), and the nightly gates (Task 35).

### 5. Gaps found

1. **Card 34 misses four PR checks.** `CONSTRAINTS.md` assigns the first three to Task 34, but its criteria do not mention them, so they could be forgotten:
   - frontend coverage (`npm --prefix frontend test -- --coverage`);
   - the vulnerability scan;
   - failing when a test is skipped (the card only asks to report the count);
   - lint and type-check of `e2e/`. This is what rejects `waitForTimeout` and skipped tests automatically, and CI does not run it today.
2. **Card 35 misses the backend coverage gate.** It lists PIT but not `:app:jacocoTestCoverageVerification`, which `CONSTRAINTS.md` runs at night.
3. **Dependabot alerts are off in the GitHub repository.** `CONSTRAINTS.md` relies on them for vulnerabilities below high. Turning them on is a repository setting, so it needs your approval: `gh api -X PUT repos/CarlosOlles/vinyl-shop-qa-showcase/vulnerability-alerts`.
4. **One header is out of date.** `frontend/src/state/query.test.ts` says the form's wiring belongs to Playwright. Since Task 47, `filters.dom.test.ts` tests it too.

### Owner question (round 1, answered)

Do you sign off C5 (full pyramid)? Please give your name and the date for the card.

- **A. Sign off, and fix the gaps in the next tasks (recommended).** The missing checks are added to cards 34 and 35, and the header is corrected in Task 34. Tasks 34 and 38 can start now. No gap affects today's results.
- **B. Close the gaps first.** The cards and the header are corrected in a separate small PR before you sign off. Tasks 34 and 38 wait for it.

Separately, with either option: may we turn on Dependabot alerts with the command above? If not, the sentence in `CONSTRAINTS.md` needs to change, and only you can change that file.

### Skills used

- test-driven-development: used for its verification rules (the repository's own commands, full suites, no skipped tests). No test was written, because no behaviour changed.
- documentation-and-adrs: its check of documents against the code led to gaps 1, 2 and 4.
- git-workflow-and-versioning: task branch, a commit with only this card, PR against `main`.

Considered and not invoked: browser-testing-with-devtools (the Playwright suite covered the browser; no manual check was needed).

**Files changed:** this card only. It stays in `In Progress` until the owner answers. **Documentation:** none needed, nothing changed in the product.

**Local state:** the `c5-check` containers, network and volume were removed; other volumes were not touched. The local image tag `vinyl-shop-app:local` now points to this build.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/64 (do not merge before the owner answers).

## Owner sign-off (2026-12-22)

Answer, from the owner Carlos Ollés in chat on 2026-12-22, to the question above with its options A and B: "continue with A".

1. **Sign-off:** C5 signed off by the owner, Carlos Ollés, on 2026-12-22 (option A).
2. **Follow-ups:** gaps 1 and 4 are now acceptance criteria of Task 34, and gap 2 of Task 35. Both cards are updated in this pull request.
3. **Still open:** the owner has not answered whether to turn on Dependabot alerts (gap 3), so the setting has not been changed.


## Review report (reviewer, round 1, 2026-12-22)

**Verdict: APPROVED.** No blocking findings. Reviewed at `7b49cfe` (clean checkout, equal to the PR head, up to date with `main` at `b503124`).

**Run again by the reviewer** (all exit 0, all equal to the card's numbers)

| Check | Result |
|---|---|
| `./gradlew build :app:jacocoTestCoverageVerification :app:pitest --rerun-tasks` | BUILD SUCCESSFUL, 21 tasks executed. `:app:test` 335, provider contract 14, OpenAPI export 1 and comparison 8; 0 failed or skipped |
| JaCoCo | 279 of 285 lines, 70 of 80 branches |
| PIT | 70 of 78 mutants killed (90%); 8 without coverage, none survived |
| `npm --prefix frontend test -- --coverage` | 172 of 172; 97.26% of lines (534 of 549) |
| `:api-tests:apiRegressionTest` | 39 of 39 |
| `npm --prefix e2e test` | 14 of 14, no retries |
| `lint` and `typecheck` in `frontend/` and `e2e/` | 0 errors |
| `git diff --exit-code frontend/pacts docs/openapi.yaml` after the build | no difference |

The API and UI suites ran against a separate Compose project, `c5-review` (ports 18090 and 15442), since removed with its volume. No other project was touched.

**Scans**
- F1, F3, F4 and F5 patterns in `app`, `api-tests`, `frontend` and `e2e`: no violation. No test file was ever deleted.
- 30 Java test classes, 19 Vitest files and 7 Playwright spec files, as the card says. A keyword scan found the header terms in all of them; the reviewer did not read every header.
- Thresholds in `app/build.gradle.kts` and `frontend/vitest.config.ts` equal those in `CONSTRAINTS.md`, which has a single commit (Task 13).
- GitHub: 0 open secret-scanning alerts. Dependabot alerts are still off, as the card says.

**Sign-off and scope**
- The card records the owner's answer, name and date, and what option A meant. It says openly that the Dependabot question is unanswered.
- The branch changes only this card and cards 34 and 35. All dependencies are in `Done`.
- Card 34 now covers the frontend coverage, vulnerability scan and skipped-test rows of `CONSTRAINTS.md` with the same thresholds, plus the `e2e/` lint and the outdated header, which the reviewer confirmed. Card 35 now has the backend coverage gate, at night as `CONSTRAINTS.md` says.

**Findings**
- Optional (Task 35): its table reports skipped tests, but no criterion makes the nightly fail on one. `CONSTRAINTS.md` asks for 0 skipped at every layer, and the full API regression runs only at night. Reusing Task 34's check would cover it.
- FYI (owner): Dependabot alerts remain undecided. `CONSTRAINTS.md` relies on them for vulnerabilities below high.
- Nit: the PR description still says only the card changes, and its card link points to the `In Progress` lane. The squash message describes the final change.

**Skill record:** present, with evidence. No behaviour changed, so no new test was needed. Documentation: no other change needed.

**Skills invoked by the reviewer:** documentation-and-adrs, test-driven-development; code-review-and-quality (preloaded).
