## Review (round 2, reviewer): APPROVED

**Scope:** PR #21 at 5dfad24; round 2 fixes in f45fd70.

**Round 1 findings:**
1. (Required) Fixed: in `CLAUDE.md` the `typecheck` bullet is back in the Frontend list, and the CI paragraph now follows the list as its own block.
2. (Optional) Done: `.env` is now created before `./gradlew build`, with a comment saying why. A failed build no longer makes the Compose logs and teardown steps fail as well.
3-5. FYI items stand. I see no new issues.

**Verification:**
- `npm --prefix frontend run lint`: passed locally.
- PR run 49773934159 on head 5dfad24: `actionlint`, `frontend-lint`, `build-and-smoke` (1m48s) and `pr-gate` all passed.
- Diff against `main` touches only owned paths: `pr.yml`, `CLAUDE.md`, `frontend/package.json` and this card.
- I did not run `./gradlew build` locally because no Docker engine is running here. The CI run above covers it, and that run is this card's verification step.

**Acceptance criteria and verification checkboxes:** all met.

## Review (round 1, reviewer): CHANGES_REQUESTED

**Scope:** PR #21 at b5e9467 (`.github/workflows/pr.yml`, `frontend/package.json` lint script, `CLAUDE.md` Commands, this card). Diff against `main` touches only owned paths.

**Verification run by the reviewer:**
- `npm --prefix frontend run lint` (with `--max-warnings 0`): passed locally.
- PR #21 run 49772218602 (read from the job log): `actionlint`, `frontend-lint`, `build-and-smoke`, `pr-gate` all SUCCESS. `build-and-smoke` log shows `:app:frontendTest` (3/3 Vitest), `:app:test` executed, `BUILD SUCCESSFUL`, both containers `Healthy`, `:api-tests:apiSmokeTest` executed and passed. PR is MERGEABLE / CLEAN.
- `./gradlew build` not run locally (no Docker engine running on this machine); relied on the CI run above, which is this card's own verification step.
- actionlint not run locally (same reason); it runs green in CI, which the card allows ("locally (or in CI)").

**Findings**

1. (Required, docs) `CLAUDE.md`: the new CI paragraph was inserted in the middle of the Frontend command list, between the `lint` bullet and the `typecheck` bullet. The `typecheck` bullet now sits under the CI paragraph as a separate list and reads as part of the CI description. Fix: move the `CI (...)` paragraph after the `typecheck` bullet (end of the Frontend list), as its own block.

2. (Optional) `build-and-smoke` failure path: if `./gradlew build` fails, `.env` has not been created yet, so `Save Compose logs` and `Stop the Compose stack` both fail on the `${DB_USERNAME:?...}` interpolation in `docker-compose.yml`. The job is red anyway and the upload step still runs (`failure()` stays true), so nothing is lost, but the extra red steps distract from the real cause. Consider creating `.env` before the build step (it holds no secrets and the build does not read it), so every compose command can always parse the file.

3. (FYI) `pr-gate` logic is sound by reading: `if: always()` on the job so a failed/cancelled dependency cannot turn it into a skipped (= passing) required check; the step fails on any `failure` or `cancelled` result; `build-and-smoke` can only be `skipped` when `frontend-lint` failed or was cancelled, which is already caught. If later jobs (Task 34) get their own `if:` conditions, revisit whether `skipped` should also fail the gate. Results are passed through `env`, not spliced into the script: good.

4. (FYI) Failure-only upload is sound: `failure()` is still true after the `always()` teardown step, `if-no-files-found: ignore` covers steps that never ran, and the paths match where Gradle and the Vitest JUnit reporter write (`app/build/test-results/frontendTest/` is included via `app/build/test-results/`).

5. (FYI) The extra `actionlint` job is acceptable and useful: official image pinned to an exact release, cheap (6 s), and it keeps future workflow edits linted. It satisfies the card's "or in CI" clause.

**Acceptance criteria:** all met (trigger, caches, JDK 25 / Node from `.nvmrc`, step order with `JAR_SOURCE=prebuilt`, `pr-gate`, artifacts on failure, comments on every job and non-obvious step). Only finding 1 blocks.

**Next round:** fix finding 1 (optionally 2), push, confirm the PR run is green, hand back to review.

# Task 10: PR pipeline v0

**Priority:** HIGH

[tag:phase-0] [tag:ci] [tag:M]

**Description:** First version of `.github/workflows/pr.yml`: build, frontend lint and tests, unit and integration tests (Testcontainers on the runner's Docker), and the API smoke against the Compose stack. It becomes the required check for merging.

**Acceptance criteria:**
- [x] Triggered on pull requests to `main`; Gradle and npm caches; JDK and Node versions match the project.
- [x] Steps: frontend lint (`npm run lint`) → `./gradlew build` → image built from that jar (no second compile, Task 08) → `.env` created from `.env.example` (Compose only reads `.env`; Task 04) → `docker compose up` → `apiSmokeTest` → `docker compose down`.
- [x] A final job named `pr-gate` that needs every other job and fails if any of them failed or was cancelled. It is the only required check (Task 14b), so jobs can be added or renamed later (Task 34) without touching branch protection.
- [x] Test reports uploaded as artifacts on failure.
- [x] Every job and non-obvious step has a comment explaining what and why.

**Verification:**
- [x] `actionlint` passes locally (or in CI).
- [x] Manual check: this task's own PR runs the workflow green, and `pr-gate` shows as a check.

**Dependencies:** 05, 07, 09

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/pr.yml`

**Estimated scope:** Medium

## Handoff (round 1, worker)

**Implementation summary:** `.github/workflows/pr.yml` runs on pull requests to `main` with four jobs:
- `actionlint`: lints the workflow files with the official `rhysd/actionlint:1.7.12` image (covers the actionlint verification in CI; a local run was not possible, see Decisions).
- `frontend-lint`: Node from `frontend/.nvmrc`, npm cache, `npm ci`, `npm run lint` (ESLint `--max-warnings 0` plus Prettier).
- `build-and-smoke` (needs `frontend-lint`): Temurin 25, `gradle/actions/setup-gradle` cache, npm cache, `./gradlew build` (unit, Testcontainers integration and frontend tests, Boot jar) → `cp .env.example .env` → `docker compose up --build -d --wait` with `JAR_SOURCE=prebuilt` (image from that jar, no second compile) → `./gradlew :api-tests:apiSmokeTest` → Compose logs on failure → `docker compose down -v` (always) → `test-reports` artifact (app and api-tests reports/test-results, Compose logs) on failure.
- `pr-gate`: `needs` every other job, `if: always()`, fails when any result is `failure` or `cancelled`.
Also `permissions: contents: read`, per-PR `concurrency` with cancel-in-progress, a `timeout-minutes` on every job, and a comment on every job and non-obvious step.

**Files changed:** `.github/workflows/pr.yml` (new), `frontend/package.json` (`lint` script: `eslint . --max-warnings 0`, from the Task 13 review, as the dispatch allowed), `CLAUDE.md` (Commands: lint note and CI paragraph), this card.

**Tests and results:**
- `npm --prefix frontend run lint` locally with `--max-warnings 0`: passed.
- PR #21 run 49771594973: `actionlint` pass (6s), `frontend-lint` pass (29s), `build-and-smoke` pass (1m51s; `:app:test` ran, both containers Healthy, `apiSmokeTest` ran), `pr-gate` pass (4s) and listed as a check. Total well under the 15-minute budget in CONSTRAINTS.md.
- Not exercised: a red run (failure path of `pr-gate` and the artifact upload); the logic is the documented `needs.*.result` pattern.

**Skills used:** ci-cd-and-automation (approach), source-driven-development (action majors checked against latest releases on 2026-12-15/16: checkout v7, setup-java v6, setup-gradle v6, setup-node v7, upload-artifact v7, actionlint 1.7.12).

**Decisions:**
- Build, image and smoke are one job: the image needs the jar the build produced, and a separate job would need an artifact round trip and a second Gradle setup.
- `build-and-smoke` needs `frontend-lint` to keep the card's step order and save runner minutes on lint failures.
- actionlint runs in CI as its own job, because auto mode blocked downloading the actionlint binary locally and the Docker engine was not running. It is also kept as a permanent check.
- Actions pinned to major tags (Dependabot `github-actions` updates them); SHA pinning can be decided in Task 34 if wanted.
- Branch protection not touched (Task 14b).

**Documentation:** CLAUDE.md Commands section updated. No ADR: the pipeline follows ADR 0002.

**Remaining issues:** setup-gradle writes its cache only on `main`, so PR runs reuse the cache once a run on `main` exists (none yet: `pr.yml` only triggers on PRs). Task 34/35 could add a `push: main` trigger or nightly to warm it.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/21

## Handoff (round 2, worker)

- Finding 1 (required): `CLAUDE.md` CI paragraph moved after the `typecheck` bullet, so the Frontend list is contiguous and CI is its own block.
- Finding 2 (optional, done): `Create .env from the template` now runs before `Build and test` in `build-and-smoke`, with a comment explaining why. When the build fails, `Save Compose logs` and `Stop the Compose stack` can then still parse `docker-compose.yml`. The build does not read `.env`. The card's step order is kept for everything except where `.env` is created, which never affected the build.
- Findings 3-5: FYI, no change.
- Files changed this round: `.github/workflows/pr.yml`, `CLAUDE.md`, this card.
- Tests: PR #21 run 49773363704 on f45fd70: `actionlint` pass (11s), `frontend-lint` pass (17s), `build-and-smoke` pass (1m55s), `pr-gate` pass (3s). The failure path (a red build) is still only checked by reading the workflow, not by running it.
