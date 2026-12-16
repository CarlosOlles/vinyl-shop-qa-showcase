# Checkpoint C2: Phase 0 complete (after Tasks 06–14b and 39)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-0] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the foundation, the PR gate and the written strategy before any feature work. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 15 and 16 depend on it.

**Acceptance criteria:**
- [x] `docker compose up --build` serves the frontend pages at `/`, `/record.html` and `/cart.html` and the API health at `/actuator/health`.
- [x] `pr.yml` runs green on a real PR and `pr-gate` is required for merging.
- [x] `docs/test-strategy.md` v1, ADRs 0001–0006 and `CONSTRAINTS.md` exist and are approved.
- [x] The v1 user story issues exist and are on the Projects board.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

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

- **Local run (2026-12-16, round 1 after the owner chose option B and started the Docker engine, server 29.10.2), Windows 11, branch `chore/C2-phase-0-complete` at `013ad10`:**
  - At first no Docker engine was running (`docker info` failed: cannot connect to `npipe:////./pipe/dockerDesktopLinuxEngine`). The owner then started one.
  - `cp .env.example .env`: `.env` was missing, so it was created from the template (git-ignored, not committed).
  - `docker compose up --build -d --wait`: image built; `Container vinyl-shop-postgres-1 Healthy`, `Container vinyl-shop-app-1 Healthy`. `docker compose ps`: `vinyl-shop-app-1 vinyl-shop-app:local Up (healthy)`, `vinyl-shop-postgres-1 postgres:18.7-alpine Up (healthy)`.
  - `curl -s -o body -w '%{http_code} %{content_type}' http://localhost:8080<path>`:
    | Path | Status | Content type | `<title>` |
    | --- | --- | --- | --- |
    | `/actuator/health` | 200 | `application/vnd.spring-boot.actuator.v3+json` | body `{"groups":["liveness","readiness"],"status":"UP"}` |
    | `/` | 200 | `text/html;charset=UTF-8` | `Catalogue \| Vinyl Shop` |
    | `/record.html` | 200 | `text/html` | `Record \| Vinyl Shop` |
    | `/cart.html` | 200 | `text/html` | `Cart \| Vinyl Shop` |
    | `/does-not-exist.html` (negative check) | 404 | `application/json` | none: no catch-all page fallback |
  - `/` references the built bundles (`src="/assets/catalogue-CYHy81sM.js"`, `href="/assets/page-CxINwUYc.js"`), not TypeScript sources.
  - `./gradlew :api-tests:apiSmokeTest` (JDK 25.0.5.1 on `PATH`): `BUILD SUCCESSFUL in 12s`; `HealthSmokeTest` tests=1, failures=0, errors=0, skipped=0.
  - `docker compose down`: containers and network removed (volume kept, no `-v`).
- **CI evidence (Linux runner, same Compose file):** pr.yml run [49781283182](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/49781283182) (PR #24, last PR merged into `main`), job `build-and-smoke`:
  - `./gradlew build`: `BUILD SUCCESSFUL in 1m 13s` (includes `:app:test`, so `StaticFrontendTest` ran and passed).
  - `docker compose up --build -d --wait`: `Container vinyl-shop-postgres-1 Healthy`, `Container vinyl-shop-app-1 Healthy` (the app healthcheck polls `/actuator/health`).
  - `./gradlew :api-tests:apiSmokeTest`: `BUILD SUCCESSFUL in 2s` (REST Assured `GET /actuator/health` against the running stack).
- **Pages:** `app/src/test/java/io/github/carlosolles/vinylshop/StaticFrontendTest.java` asserts that `/` forwards to `index.html` (title `Catalogue | Vinyl Shop`), `/record.html` and `/cart.html` (title `Cart | Vinyl Shop`) are served as `text/html` from the packaged `static/` and reference built assets, not TypeScript sources. It runs against a Spring context with MockMvc, not against the Compose container over HTTP.
- **Result:** criterion 1 was observed end to end in the local run above. The remaining gap is test coverage only: no automated test in CI requests the pages from the running Compose stack over HTTP (see gap 1).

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

**Signed off** by the owner, Carlos Ollés, on 2026-12-16 (answer in chat: "Sign off, follow-ups 1-3"; option A). The answer also approves `docs/test-strategy.md`, ADRs 0001–0006 and `CONSTRAINTS.md` as v1.

- Follow-up 1 becomes Task 40 "Pages over HTTP smoke on the running stack" (MEDIUM, depends on 09).
- Follow-up 2 becomes Task 41 "Test strategy names JUnit 6" (LOW, depends on 12).
- Follow-up 3 becomes Task 42 "Warm the Gradle CI cache from main" (MEDIUM, depends on 10).
- Follow-up 4 (version marker on the test strategy) was not taken.

### Gaps and suggested follow-ups found in this run

1. **Test-coverage gap: no automated test fetches the pages from the Compose stack over HTTP.** They were checked by hand in this run (see 1). In CI only `StaticFrontendTest` (MockMvc) covers them. Suggested follow-up: a tiny API smoke test (or a CI `curl` step) asserting `200 text/html` for `/`, `/record.html`, `/cart.html` on the running stack, or accept that Playwright (Task 31) covers it later.
2. **`docs/test-strategy.md` says JUnit 5** (unit, Pact provider, API E2E rows) while `gradle/libs.versions.toml` pins `junit = "6.1.3"` (the BOM / Jupiter on JUnit 6). Suggested follow-up: a docs task to say "JUnit (Jupiter, 6.x)" in the strategy. (`pitest-junit5-plugin` and `pact-provider-junit5` are artifact names and stay.)
3. **Gradle CI cache only fills from `main` runs:** `gh api .../actions/caches` lists only `node-cache-*` entries for `refs/pull/21..24/merge`, no Gradle cache. `setup-gradle` writes the cache only on the default branch by default and no workflow runs on `push` to `main` yet, so every PR build starts cold. Suggested follow-up: run pr.yml (or a small cache-warming job) on `push: main`, or accept until the nightly/main pipelines exist.
4. **No explicit version marker on the test strategy** ("v1"). Optional: add a version/date line so later checkpoints can refer to it.

## Handoff (worker, round 1)

- **Summary:** collected the C2 evidence above; no code or docs changed (a gap becomes a new task, per this card).
- **Files changed:** this card only (moved TODO -> In Progress, evidence appended).
- **Tests:** after the owner started Docker, ran `docker compose up --build -d --wait`, the curl checks and `./gradlew :api-tests:apiSmokeTest` (1/1 passed), then `docker compose down`. No other local build. CI evidence is cited above.
- **Skills used:** none beyond the worker workflow.
- **Documentation:** none needed; the card is the record.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/25 (pr-gate green; not to be merged before the owner signs off).

## NEEDS-OWNER: sign-off for Checkpoint C2

**Question:** Do you sign off Phase 0 (C2)?

- **Context:** you chose option B and started Docker. Criterion 1 is now evidenced by a local run: the stack is healthy, the three pages and `/actuator/health` return 200 with the expected content types, and the API smoke tests pass (section 1). Criteria 2–4 are evidenced from GitHub. No criterion is still open; the gaps below are follow-ups only.
- **Options:**
  - **A.** Sign off; record your name and the date here, and pick which follow-ups (1–4 above) become tasks.
  - **C.** Do not sign off; name the gap to fix first.
- **Consequences:** tasks 15 and 16 stay blocked until this card has your answer.
- **Recommendation:** A, with follow-ups 1 (cheap smoke on the pages over HTTP), 2 (JUnit wording) and 3 (Gradle cache on `main`) as new small tasks; 4 optional.
- **Also confirm:** that `docs/test-strategy.md`, ADRs 0001–0006 and `CONSTRAINTS.md` are approved as v1.

**Owner answer (2026-12-16, Carlos Ollés):** option A. "Sign off, follow-ups 1-3". The answer also approves the strategy, ADRs 0001–0006 and `CONSTRAINTS.md` as v1. Tasks 40–42 were created in `tasks/board/TODO/` and added to `tasks/plan.md` (start of Phase 1). Card moved to To Review.

## Review (reviewer, round 1, 2026-12-16)

**Verdict: APPROVED**

- **Owner decision recorded faithfully:** section 5 and the owner answer quote "Sign off, follow-ups 1-3" (option A), with name and date, the v1 approval of the strategy, ADRs 0001–0006 and `CONSTRAINTS.md`, follow-ups 1–3 mapped to Tasks 40–42 and follow-up 4 marked not taken. Matches the decision relayed by the orchestrator; unchanged by this review.
- **Evidence:** criterion 1 has the local Compose run (both containers healthy, `/`, `/record.html`, `/cart.html` 200 `text/html` with the right titles, `/actuator/health` 200 UP, 404 negative check, `apiSmokeTest` 1/1) plus CI run 49781283182; criteria 2–4 cite gh output (PRs #21/#22/#24 all checks SUCCESS, ruleset 29684569 requiring `pr-gate` strict, issues #8–#12 on project #1). Spot-checked: `junit = "6.1.3"` and the `junit5` artifact names in `gradle/libs.versions.toml`; three "JUnit 5" mentions in `docs/test-strategy.md`; `pr.yml` triggers only on `pull_request` with `setup-gradle@v6`; `actions/caches` lists only `node-cache-*` for `refs/pull/*/merge` (no Gradle entry). All as stated.
- **Cards 40–42:** follow the existing format (title, priority, tags, description, acceptance criteria, verification, dependencies, parent/children, files, scope). Scopes are sensible; 40 targets the existing `api-tests` package and smoke tag so `pr.yml` needs no change; 41 keeps the real `junit5` artifact coordinates; 42 asks for doc checks on setup-gradle, a working `concurrency` group without a PR number (the current group uses `github.event.pull_request.number`), and keeps `pr-gate` as the only required check. Priorities (MEDIUM/LOW/MEDIUM) are reasonable.
- **plan.md:** 40–42 added at the start of Phase 1 (after C2) and the parallelization note correctly says to serialise 42 with Task 34 (both edit `pr.yml`).
- **Scope:** branch diff touches only the C2 card, the three new cards and `tasks/plan.md`. No code changed, so no local test run is needed beyond `pr-gate` on the PR.
- **Nit (not blocking):** cards 40–42 list only 09 / 12 / 10 as dependencies, while other Phase 1 cards also list C2 (e.g. 15: "05, C2"). C2 lands as Done in this same PR, so scheduling is unaffected.
