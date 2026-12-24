# Task 73: Regenerate the pact when pact-js is updated

**Priority:** LOW

[tag:phase-3] [tag:docs] [tag:contract] [tag:XS]

**Description:** The library writes its version into the committed pact, so a pull request of Dependabot that updates `pact-js` fails in the `contract` job until somebody generates the file again ([run 51252474798](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252474798)). From `triage-failure-4` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [x] The section "Contract testing" of `docs/test-strategy.md` says why the job fails after such an update, how to recognise it (only the version line of the pact differs) and what to run.
- [x] A comment next to the npm updates in `.github/dependabot.yml` points to that section.
- [x] If more than the version line differs, the text says to treat it as a real change of the contract.

**Verification:**
- [x] The command in the text, run with another version of `pact-js` in a temporary worktree, changes only the version line, and the `contract` checks then pass.
- [x] `pr-gate` is green.

**Dependencies:** 28, 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`
- `.github/dependabot.yml` (comment only)

**Estimated scope:** XS

**Notes:**
- The proposal was to write it down or to automate it. Writing it down is enough: a workflow that commits to the pull requests of Dependabot would need permission to write, for something that takes one command.

## Review report (round 1, 2026-12-24): APPROVED

Reviewed at `72ca254`. No blocking findings.

**Trial, repeated in my own temporary worktree** (never committed, removed afterwards). I changed `package.json` and the lockfile as Dependabot does, starting from 17.1.5.

| | 17.1.6 | 17.1.4 |
|---|---|---|
| `./gradlew contractTest` | passes (run in PowerShell) | passes (run in Bash) |
| Lines changed in the pact | 3: `pact-js`, `ffi` 0.5.8 to 0.5.14, `models` 1.3.16 to 1.3.18 | 1: `pact-js` |
| Drift check before staging the new pact | fails | not repeated |
| `./gradlew contractTest :app:openApiCheck --rerun-tasks`, with the new pact staged | passes: 14 consumer tests, 14 provider tests | not repeated |
| Drift check with the new pact staged | passes | not repeated |

**Different from the card, and right.** The card says that only the version line differs. With 17.1.6 that is false, so the text also allows the versions of `ffi` and `models`. The handoff and the pull request say so. `interactions` and `pactSpecification` do not change with either version.

**Text**
- The example is the real difference of run 51252474798, and the name of the step matches `pr.yml`.
- `contractTest` installs the new version, writes the pact and then verifies the API, as step 1 says (`app/build.gradle.kts`).
- The comment in `dependabot.yml` names an existing section. No setting changed.
- Only the owned paths change. No secrets.

**Skill record:** complete, with evidence. Skipping `test-driven-development` is right, because no behaviour changes.

**`pr-gate`:** green at `72ca254`. `main` had moved, so it is merged into the branch, and the pull request is merged only if `pr-gate` is green again on the last commit.

**Skills used in the review:** `code-review-and-quality` (preloaded), `documentation-and-adrs`.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/110

**Done**
- `docs/test-strategy.md`: new subsection "Updating `pact-js`" in "Contract testing": why the job fails, how to recognise it, what to run, and when to treat the difference as a real change.
- `.github/dependabot.yml`: a comment above the npm updates that points to it. No setting changed.

**Different from the card: "only the version line" is not always true.** The card says that only the version line of the pact differs. That was so for 17.1.5, but 17.1.6, the next update Dependabot can propose, also changes `ffi` and `models` under `pactRust`, because it brings a new native library. With the words of the card, that update would be taken for a real change of the contract. The text therefore allows only the version numbers of `pact-js`, `ffi` and `models`. Anything else, `pactSpecification` included, is a real change.

**Trial** (temporary worktree from `main` with 17.1.5, never committed, removed afterwards)

| | 17.1.4 | 17.1.6 |
|---|---|---|
| Lines changed in the pact by `./gradlew contractTest` | 1 (`pact-js`) | 3 (`pact-js`, `ffi`, `models`) |
| Drift check of the `contract` job before staging the new pact | fails | fails |
| `./gradlew contractTest :app:openApiCheck --rerun-tasks` | passes | passes |
| Drift check with the new pact staged | passes | passes |

- The example in the text is the real difference of run 51252474798.
- The trial ran on Windows with the Node of `frontend/.nvmrc`, which Gradle downloads. The job runs on Linux; there, only the update to 17.1.5 has been seen (PR 78).
- The documentation of Pact JS says nothing about these version fields ([consumer guide](https://docs.pact.io/implementation_guides/javascript/docs/consumer)), so the text rests on the trial and on that run.

**Skills used**
- `documentation-and-adrs`: every claim of the text compared with the trial, the run or `app/build.gradle.kts`. No ADR, because no decision changes.
- `source-driven-development`: the Pact guide read, and the gap above noted.
- `ci-cd-and-automation`: the steps of the `contract` job repeated locally, and the check left as strict as it was.
- Skipped: `test-driven-development`, because no behaviour or test changes.

**Remaining:** `pr-gate` has to be green on the PR.
