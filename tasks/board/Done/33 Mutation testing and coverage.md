## Review (round 1): APPROVED

Reviewed at `d6eb14f`, based on the current `main` (`11e7344`). No blocking findings.

**Acceptance criteria**

- PIT mutates only `domain` and `service` and runs 17 unit tests; the `*IntegrationTest` classes are excluded, and those are the only two in these packages that use Spring or Docker. The comments explain mutants, scope, why only unit tests, and where the report is; the strategy explains how to read it.
- JaCoCo writes HTML and XML, excludes nothing and uses the limits of `CONSTRAINTS.md` (80% lines, 70% branches). PIT uses 80%.
- The strategy sections "Mutation testing" and "Coverage" are complete. The frontend gate is in Task 47 by the owner's decision, so its absence is not a finding.

**Run by the reviewer**

| Check | Result |
|---|---|
| `./gradlew :app:pitest --rerun` | Passes: 70 of 78 killed (90%), 0 survived, 8 `NO_COVERAGE` (`Cart.getId` and seven `Record` getters, as documented); 16 s |
| `./gradlew :app:test --rerun :app:jacocoTestCoverageVerification build` | Passes: 279 of 285 lines (97.9%), 70 of 80 branches (87.5%) |
| Test counts | 335 app tests, re-run. 14 contract, 8 openapi-diff, 1 export and 136 frontend were up to date from earlier runs. 0 failed, 0 skipped |
| PIT threshold raised to 95 | Fails: "Mutation score of 90 is below threshold of 95" |
| Line limit alone raised to 0.99 | Fails: ratio 0.97 |
| Branch limit alone raised to 0.90 | Fails: ratio 0.87 |
| `addJUnitPlatformLauncher = true` | Fails with "did not pass without mutation", so the workaround is needed |

The build file was restored after each experiment. The 33.7% frontend figure was not measured again.

**Documentation checked:** the gradle-pitest-plugin changelog (launcher detection fixed in 1.20.0, unreleased), the Gradle JaCoCo plugin guide (the report does not depend on `test`; the verification is not part of `check`) and the JaCoCo change history (Java 25 since 0.8.14).

**Findings, none blocking**

- **Optional, follow-up in Task 35:** its card lists PIT but not `:app:jacocoTestCoverageVerification`. Until the nightly runs both, neither gate is enforced automatically. The handoff says so; the card of Task 35 should too.
- **FYI, owner only:** the "Frontend unit coverage" row of `CONSTRAINTS.md` still says Task 33 wires it in. It is now Task 47.

**Scope and skills.** Only owned paths changed; no secrets, no lowered threshold, no skipped test. The worker's skill record is present and has evidence. Skills invoked by the reviewer: `source-driven-development`, `documentation-and-adrs`, `code-review-and-quality`.

---

## Answered: how should the frontend reach 80% line coverage?

**Context.** `CONSTRAINTS.md` asks for at least 80% of lines in `frontend/src`, measured by Vitest, on every PR, and assigns it to this task. Counting every file, the 136 unit tests cover **33.7% (185 of 549 lines)**. 440 lines are needed.

| Part of `frontend/src` | Covered lines |
|---|---|
| Logic modules (`api` client, `*-view.ts`, `state`, `price.ts`) | 180 of 181 (99.4%) |
| Page and component wiring: `cart.ts` 0/121, `filters.ts` 0/85, `catalogue.ts` 0/55, `header.ts` 3/34, `record-detail.ts` 0/29, `add-to-cart.ts` 2/17, `dom.ts` 0/9, `page.ts` 0/4 | 5 of 354 (1.4%) |
| Pact test support in `src/api` (`pact-setup.ts`, `pact-global-setup.ts`) | 0 of 14 |

The wiring creates elements and listens to events, so it needs a DOM. The unit tests run in Node without one, on purpose: `vitest.config.ts` and the strategy leave the DOM to Playwright. More tests of the current kind can add one line at most.

**Options**

- **A. Test the wiring in Vitest with an emulated DOM (jsdom or happy-dom). Recommended.** `CONSTRAINTS.md` stays as it is. Cart, filters and catalogue alone would bring it to about 81%; this is arithmetic, not tried yet. The wiring has real rules (the double-click guard on Remove, only the latest cart change being shown, where the focus goes) that are cheaper to test here than in a browser. Costs: one new dev dependency, a change to the "no DOM in unit tests" rule, some overlap with the Playwright cases of Task 32, and more work than this Small card. An emulated DOM does not prove layout or real focus behaviour, so Playwright stays.
- **B. Apply the 80% to the logic modules only.** Passes today at 99.4%. You would have to change `CONSTRAINTS.md`, because it narrows the scope. The wiring would have no coverage number, and logic added there later would go unnoticed.
- **C. Add the coverage of the Playwright runs.** Measures the real browser. It needs the running application, so it fits the nightly and not every PR, and `CONSTRAINTS.md` would have to change too. It is the most work: collecting browser coverage, mapping it to the sources and merging it.

**Also to decide:** the backend part is finished and does not depend on this. It can merge first if the frontend coverage moves to its own card, which must be done before Task 34 adds the check to the PR pipeline.

**State of the branch when this was asked.** The frontend check is configured with the 80% threshold and nothing excluded, so `npm --prefix frontend test -- --coverage` fails today. `npm test`, `./gradlew build` and the PR pipeline do not run it and are green.

**Answer (owner, 2026-12-22, in chat):** "go with A". The backend part of this task merges now; the emulated DOM tests and the frontend coverage gate move to Task 47, which C5 waits for.

---

# Task 33: Mutation testing and coverage

**Priority:** MEDIUM

[tag:phase-1] [tag:quality] [tag:S]

**Description:** PIT (Gradle plugin `info.solidsoft.pitest`) on `domain` and `service` and JaCoCo coverage, with thresholds from `CONSTRAINTS.md`, explained in comments and in the strategy doc.

**Acceptance criteria:**
- [x] PIT limited to `domain` and `service`, running unit tests only (`targetTests` excludes the Spring and Testcontainers tests, which would start a context and a container for every mutation run); comments explain what a mutant is, why that scope, why only unit tests, and how to read the report.
- [x] JaCoCo HTML/XML reports; thresholds enforced as agreed in Task 13.
- [x] Mutation testing section of `docs/test-strategy.md` completed.

**Verification:**
- [x] `./gradlew :app:pitest` runs and meets the threshold.
- [x] `./gradlew :app:jacocoTestReport` produces the report.

**Dependencies:** 13, 21, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`
- `docs/test-strategy.md`

**Estimated scope:** Small

## Handoff (ready for review)

**Done.** PIT, JaCoCo and their thresholds in `app/build.gradle.kts`; "Mutation testing" and "Coverage" in `docs/test-strategy.md`; commands in `CLAUDE.md`. After the owner's answer the frontend coverage setup was taken out of this branch (`frontend/` is as on `main`); Task 47 adds it. The version catalog already had the PIT and JaCoCo versions, so it did not change.

**Results** (after merging `origin/main` with Tasks 30 and 32)

- `./gradlew :app:pitest`: 70 of 78 mutants killed (90%, threshold 80%), test strength 100%, 12 s of mutation analysis. The 8 others are plain getters no unit test calls; no tests were added for them (reason in the strategy).
- `./gradlew :app:jacocoTestCoverageVerification`: 279 of 285 lines (97.9%), 70 of 80 branches (87.5%).
- The three limits do fail the build: checked before the merge by raising them temporarily to 95% (PIT) and 99.9% (JaCoCo).
- `./gradlew build`: green. 335 backend tests, 14 contract, 8 openapi-diff, 1 export; 136 frontend unit tests; 0 failed, 0 skipped. The contract and OpenAPI runs were up to date from before the merge, which changed none of their inputs.

**Decisions**

- `addJUnitPlatformLauncher = false`: gradle-pitest-plugin 1.19.0 does not see the versions Spring Boot manages and put launcher 1.14.4 next to JUnit 6.1.3, so PIT rejected every test class ("did not pass without mutation"). The launcher the build already declares is used instead. The plugin's changelog lists the fix for 1.20.0, not released yet.
- JaCoCo counts only the `test` task, not the contract and OpenAPI export runs.
- Neither gate is in `check`; Task 35 has to run `:app:pitest` and `:app:jacocoTestCoverageVerification` in the nightly.
- Java 25 support: JaCoCo since 0.8.14 (0.8.16 used), PIT 1.31.0 checked by running it. The pitest-junit5-plugin README does not mention JUnit 6; it works here.

**Skills used**

- `source-driven-development`: PIT, gradle-pitest-plugin, JaCoCo, Gradle and Vitest docs read (first run) before configuring.
- `incremental-implementation`: PIT, then JaCoCo, each run before the next.
- `debugging-and-error-recovery`: the launcher conflict, confirmed in the dependency tree and the plugin source before the fix.
- `test-driven-development`: invoked; no test was added, because no mutant survived. The gates were seen failing.
- `documentation-and-adrs`: strategy sections; no ADR, the decisions are in `CONSTRAINTS.md` and ADR 0002.

- `git-workflow-and-versioning`: only owned paths staged, staged diff checked, separate commit for the removal.

**Remaining.** The frontend coverage gate: Task 47, which also updates "Coverage" in the strategy. `tasks/plan.md` is not ticked: its boxes are not used, the finished tasks are unticked too.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/62
