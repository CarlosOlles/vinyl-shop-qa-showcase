# Task 13: Quality bar in CONSTRAINTS.md

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:S]

**Description:** Record the project's quality bar as a written contract with the `constraint-driven-development` skill (interview with the owner), so no later change can quietly lower it: no skipped tests, no `waitForTimeout`, coverage and mutation thresholds, documentation headers on tests.

**Acceptance criteria:**
- [x] `CONSTRAINTS.md` lists each dimension, its threshold and how it is enforced (CI step, review checklist).
- [x] Thresholds agreed with the owner (defaults proposed where there is no number in mind).
- [x] `CLAUDE.md` points to `CONSTRAINTS.md`.

**Verification:**
- [x] Manual check: owner approves the document.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `CONSTRAINTS.md`
- `CLAUDE.md`

**Estimated scope:** Small

---

## Owner questions (round 1, 2026-12-15)

The `constraint-driven-development` skill needs an interview with the owner, which a worker cannot run. A full draft with proposed defaults is in `CONSTRAINTS.md` in the worktree `../vinyl-shop-qa-showcase-worktrees/13-constraints` (branch `chore/13-constraints`, not committed yet). Answer each question with the letter, "default", or your own number. "Approve as drafted" answers all four with the recommendation.

**Context.** The code base is a skeleton (no business logic yet), so "measure today and hold the line" gives no useful numbers; the draft sets absolute targets instead, chosen so green-field code written with its tests can meet them. Nothing in the floor fails on the current code (checked with a diff scan for skips, sleeps, `waitForTimeout` and suppressions: no matches).

**Q1. Which optional dimensions should be enforced, beyond the floor and the rows already in the plan (typecheck, lint, tests, contracts, OpenAPI, JaCoCo, PIT, flaky, PR time)?**
- (a) Frontend unit coverage with Vitest (`coverage.thresholds`, e.g. lines ≥ 80%). Cost: `@vitest/coverage-v8` added to Task 33 or a new task. Consequence if not: the frontend has tests but no number.
- (b) Dependency vulnerabilities gated (nothing high or above), with Dependabot alerts or `osv-scanner` in the PR pipeline. Cost: one CI step (Task 34). Adds a second external check besides secret scanning.
- (c) Accessibility with axe on the three pages (zero critical or serious). Cost: `@axe-core/playwright`, needs the Playwright project; the plan lists it as an extra.
- (d) None of these.
- **Recommendation: (a) and (b).** Both are cheap, and (b) gives the bar an outside opinion the agents cannot argue with. (c) stays out of scope until the plan's extras.

**Q2. Thresholds for coverage and mutation testing (nightly, Task 33).**
- Draft: JaCoCo lines ≥ 80%, branches ≥ 70% on `app`; PIT mutation score ≥ 80% on `domain` + `service`.
- Alternatives: skill defaults (PIT ≥ 60% to start, raised later), or stricter (PIT ≥ 90%).
- Consequence to know: with any threshold below 100%, the planned v2 bug (`>=` becomes `>`, plan section 6) can leave one surviving mutant without failing the nightly; it shows in the report but not as a red build. If you want that scenario to turn the nightly red, the threshold must be high enough (or 100% on `domain`).
- **Recommendation: as drafted (80 / 70 / 80).** Decide the v2 scenario when Task 33 lands, with real numbers.

**Q3. When a numbered check fails, block or warn?**
- (a) Block everywhere: PR checks fail `pr-gate`; nightly thresholds fail the nightly run.
- (b) Block on the floor and PR checks, warn only for coverage and mutation during the first two weeks after Task 33.
- **Recommendation: (a).** This is a QA portfolio; a warning nobody reads contradicts its point, and the code is new enough to meet the numbers from the start.

**Q4. Maximum wall-clock time for the PR fast suite (`pr.yml`)?**
- Draft: ≤ 15 minutes. Alternatives: 10 minutes (tighter; may need splitting jobs once Playwright smoke and Compose are in) or 20 minutes.
- **Recommendation: 15 minutes.**

After the answers, the worker updates `CONSTRAINTS.md`, removes the "proposal" note, and moves the card to To Review. The card's verification ("owner approves the document") is met by the same answer.

## Owner answers (2026-12-15)

"Approve as drafted":
- **Q1:** (a) frontend unit coverage with Vitest and (b) dependency-vulnerability gate. (c) accessibility stays out of scope.
- **Q2:** JaCoCo ≥ 80% lines and ≥ 70% branches on `app`; PIT ≥ 80% on `domain` + `service`. The v2 `>=`/`>` scenario is decided when Task 33 lands.
- **Q3:** (a) block everywhere.
- **Q4:** PR fast suite ≤ 15 minutes.

The same answer approves the document (the card's verification item).

## Handoff (round 1, final)

**Finalisation after the owner's answers.** Removed the "proposal" note and "(proposed)" label; added "every numbered check blocks" (Q3) to "How this file is used"; moved frontend unit coverage (≥ 80% lines in `frontend/src`, Vitest `coverage.thresholds` with `@vitest/coverage-v8`, wired in Task 33, PR in Task 34) and dependency vulnerabilities (0 high or critical, scanner chosen in Task 34) into "Enforced with numbers"; "Measured, not yet enforced" is now empty. All acceptance criteria and the verification item are met.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/15 (branch `chore/13-constraints`, rebased onto `9d1f50c`; no conflict in `CLAUDE.md`).

**Follow-up for the orchestrator.** Cards 33 and 34 are not owned here: card 33 should mention adding `@vitest/coverage-v8` with an 80% lines threshold, and card 34 the dependency-vulnerability step and the frontend coverage run on PRs.

## Handoff (round 1, draft)

**Implementation summary.** Drafted `CONSTRAINTS.md` with the `constraint-driven-development` skill: a floor (F1–F9: no skips, no weakened assertions or thresholds, no fixed waits, no suppressions, no stubs, no secrets, test headers, commented config, lowest layer first), a table of numbered dimensions with threshold, rationale, command, where it runs and which task wires it in, a "measured, not yet enforced" table, out-of-scope items and an empty exceptions table. `CLAUDE.md` now points to it instead of saying it will be created.

**Files changed.** `CONSTRAINTS.md` (new), `CLAUDE.md` (one line in Rules), this card (moved to In Progress; questions and handoff).

**Tests and checks.** No code changed, so no build or test run is needed. Floor check on the current tree: `git grep` for `@Disabled|@Ignore|.skip(|.fixme(|.only(|waitForTimeout|Thread.sleep|@ts-ignore|@ts-nocheck|eslint-disable|@SuppressWarnings|istanbul ignore|v8 ignore` in `app`, `api-tests`, `frontend`: no matches (exit 1).

**Skills used.** `constraint-driven-development`.

**Decisions.** The interview was not run (workers do not talk to the owner); the four skill questions are on this card instead, each with a default. Absolute targets instead of ratchets because nothing is measurable yet. Every numbered row names the task that wires its check, so no row claims enforcement that does not exist today.

**Documentation.** `CONSTRAINTS.md` is the document. `docs/ai-assisted-development.md` already says only the owner changes the quality bar; no workflow change, so it is not edited. `docs/test-strategy.md` already says the PIT thresholds live in `CONSTRAINTS.md`.

**Remaining issues.** None (owner answered; see above).
