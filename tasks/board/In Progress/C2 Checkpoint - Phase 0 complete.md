# Checkpoint C2: Phase 0 complete (after Tasks 06–14b and 39)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-0] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the foundation, the PR gate and the written strategy before any feature work. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 15 and 16 depend on it.

**Acceptance criteria:**
- [ ] `docker compose up --build` serves the frontend pages at `/`, `/record.html` and `/cart.html` and the API health at `/actuator/health`.
- [ ] `pr.yml` runs green on a real PR and `pr-gate` is required for merging.
- [ ] `docs/test-strategy.md` v1, ADRs 0001–0006 and `CONSTRAINTS.md` exist and are approved.
- [ ] The v1 user story issues exist and are on the Projects board.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C1, 06, 07, 08, 09, 10, 11, 12, 13, 14, 39

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

---

## Checkpoint evidence (round 1, collected 2026-12-16 by the backlog worker)

All evidence below was produced in this run with `gh` and local commands; nothing is copied from earlier handoffs. Main was at `2496b20` (Task 14 rollup, PR #24).

### 1. Compose stack serves the pages and `/actuator/health`

- **Local run: not done.** No Docker engine was running on this machine during the run (`docker info` failed: cannot connect to `npipe:////./pipe/dockerDesktopLinuxEngine`). I did not start one and did not run `docker compose up --build` locally.
- **CI evidence (Linux runner, same Compose file):** pr.yml run [49781283182](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/49781283182) (PR #24, last PR merged into `main`), job `build-and-smoke`:
  - `./gradlew build`: `BUILD SUCCESSFUL in 1m 13s` (includes `:app:test`, so `StaticFrontendTest` ran and passed).
  - `docker compose up --build -d --wait`: `Container vinyl-shop-postgres-1 Healthy`, `Container vinyl-shop-app-1 Healthy` (the app healthcheck polls `/actuator/health`).
  - `./gradlew :api-tests:apiSmokeTest`: `BUILD SUCCESSFUL in 2s` (REST Assured `GET /actuator/health` against the running stack).
- **Pages:** `app/src/test/java/io/github/carlosolles/vinylshop/StaticFrontendTest.java` asserts that `/` forwards to `index.html` (title `Catalogue | Vinyl Shop`), `/record.html` and `/cart.html` (title `Cart | Vinyl Shop`) are served as `text/html` from the packaged `static/` and reference built assets, not TypeScript sources. It runs against a Spring context with MockMvc, not against the Compose container over HTTP.
- **Gap:** nothing in CI requests `/`, `/record.html` or `/cart.html` from the running Compose stack over HTTP. Confidence is high (same jar, same resources), but the literal criterion "`docker compose up --build` serves the pages" was not observed end to end in this run. The owner can confirm locally with a running Docker engine:
  ```
  cp .env.example .env   # once
  docker compose up --build -d --wait
  curl -sI http://localhost:8080/ http://localhost:8080/record.html http://localhost:8080/cart.html
  curl -s http://localhost:8080/actuator/health
  docker compose down -v
  ```

### 2. `pr.yml` green on a real PR; `pr-gate` required

- `gh pr view <n> --json statusCheckRollup` for the last three PRs merged into `main`; every check `SUCCESS`:
  | PR | Title | Merged (UTC) | actionlint | frontend-lint | build-and-smoke | pr-gate |
  | --- | --- | --- | --- | --- | --- | --- |
  | #21 | PR pipeline v0 | 2026-12-16 10:27 | SUCCESS | SUCCESS | SUCCESS | SUCCESS |
  | #22 | Protect main with the PR check | 2026-12-16 11:01 | SUCCESS | SUCCESS | SUCCESS | SUCCESS |
  | #24 | chore(14): close GitHub repository setup parent | 2026-12-16 11:05 | SUCCESS | SUCCESS | SUCCESS | SUCCESS |
- The gate also goes red when it should: `gh run list --workflow pr.yml` shows runs 49777894079 and 49778078930 on the throwaway branch `test/14b-throwaway-failing` with conclusion `failure` (Task 14b's deliberate failing PR).
- `gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets/29684569`: ruleset "Protect main", `enforcement: active`, target `refs/heads/main`, `bypass_actors: []`; rules `deletion`, `non_fast_forward`, `pull_request` (`allowed_merge_methods: [squash]`, 0 approvals required), `required_status_checks` = `pr-gate` (integration 15368, GitHub Actions) with `strict_required_status_checks_policy: true` (branch must be up to date).
- `gh api repos/CarlosOlles/vinyl-shop-qa-showcase`: public, MIT, default branch `main`, squash only (merge commit and rebase off), delete branch on merge on.
- This card's own PR [#25](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/25) is a further real PR: pr.yml run [49782149090](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/49782149090) passed (actionlint, frontend-lint, build-and-smoke 2m9s, pr-gate).

### 3. Strategy, ADRs and constraints exist

- `docs/test-strategy.md` exists (layer table, goals, schedule). It carries no explicit "v1" marker; it is the version merged by Task 12 (`204f343`).
- `docs/adr/0001`–`0006` exist with `Status: Accepted`; `0007-database-settings-from-db-env-vars.md` also exists (Accepted). `docs/adr/README.md` and `0000-template.md` are present.
- `CONSTRAINTS.md` exists, header "Agreed with the owner on 2026-12-15 (Task 13)", added in `7f31e90`.
- **Approval** of these documents is the owner's call and is part of the sign-off question below.

### 4. v1 user story issues on the Projects board

- `gh issue list --state all`: issues #8 Catalogue with pagination, #9 Record detail, #10 Combinable catalogue filters, #11 Accent- and case-insensitive search, #12 Cart; all open, labels `enhancement`, `user-story`, `v1`.
- `gh project list --owner CarlosOlles`: project #1 "Vinyl Shop — product user stories" (private, as decided by the owner on 2026-12-15).
- `gh project item-list 1 --owner CarlosOlles`: items #8, #9, #10, #11, #12, all with status `Backlog`.

### 5. Owner sign-off

Pending: see the question below.

### Gaps and suggested follow-ups found in this run

1. **Pages over HTTP on the Compose stack are not checked anywhere** (see 1). Suggested follow-up: a tiny API smoke test (or a CI `curl` step) asserting `200 text/html` for `/`, `/record.html`, `/cart.html` on the running stack, or accept that Playwright (Task 31) covers it later.
2. **`docs/test-strategy.md` says JUnit 5** (unit, Pact provider, API E2E rows) while `gradle/libs.versions.toml` pins `junit = "6.1.3"` (the BOM / Jupiter on JUnit 6). Suggested follow-up: a docs task to say "JUnit (Jupiter, 6.x)" in the strategy. (`pitest-junit5-plugin` and `pact-provider-junit5` are artifact names and stay.)
3. **Gradle CI cache only fills from `main` runs:** `gh api .../actions/caches` lists only `node-cache-*` entries for `refs/pull/21..24/merge`, no Gradle cache. `setup-gradle` writes the cache only on the default branch by default and no workflow runs on `push` to `main` yet, so every PR build starts cold. Suggested follow-up: run pr.yml (or a small cache-warming job) on `push: main`, or accept until the nightly/main pipelines exist.
4. **No explicit version marker on the test strategy** ("v1"). Optional: add a version/date line so later checkpoints can refer to it.

## Handoff (worker, round 1)

- **Summary:** collected the C2 evidence above; no code or docs changed (a gap becomes a new task, per this card).
- **Files changed:** this card only (moved TODO -> In Progress, evidence appended).
- **Tests:** no build or test run locally (no Docker engine running; checkpoint is evidence collection). CI evidence cited above.
- **Skills used:** none beyond the worker workflow.
- **Documentation:** none needed; the card is the record.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/25 (pr-gate green; not to be merged before the owner signs off).

## NEEDS-OWNER: sign-off for Checkpoint C2

**Question:** Do you sign off Phase 0 (C2)?

- **Context:** criteria 2–4 are evidenced above from GitHub. Criterion 1 is evidenced only by CI (Compose stack healthy, `/actuator/health` smoke green) plus `StaticFrontendTest` for the three pages; no local `docker compose up --build` was run because no Docker engine was running.
- **Options:**
  - **A.** Sign off as is; record name and date here, and pick which follow-ups (1–4 above) become tasks.
  - **B.** First run the local `curl` commands in section 1 yourself (or start Docker so a worker can), then sign off.
  - **C.** Do not sign off; name the gap to fix first.
- **Consequences:** tasks 15 and 16 stay blocked until this card has your answer.
- **Recommendation:** A, with follow-ups 1 (cheap smoke on the pages over HTTP), 2 (JUnit wording) and 3 (Gradle cache on `main`) as new small tasks; 4 optional.
- **Also confirm:** that `docs/test-strategy.md`, ADRs 0001–0006 and `CONSTRAINTS.md` are approved as v1.
