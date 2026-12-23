# Checkpoint C6: Phase 1 complete (after Tasks 34–38)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms Phase 1 is done before Phase 2 (deployment) is planned. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Phase 2 tasks will depend on it.

**Acceptance criteria:**
- [x] `pr.yml` green and required; `nightly.yml` green on a manual run.
- [x] Allure report with history on GitHub Pages; Slack message received.
- [x] Traceability, triage guide and bug log in place.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C5, 34, 35, 36, 37, 38

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

## Owner sign-off

**Signed off by Carlos Ollés (owner) on 2026-12-23**, in chat: "sí, en dos tareas" (option 1).

- **Slack:** the owner confirmed, with a screenshot, that the message of this checkpoint's nightly ([51294499773](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51294499773), commit `3d8d0fc`) arrived at 10:13 in Madrid. This closes point 3 of "Not verified" below, and the "Verification" box.
- **Follow-up tasks:** proposal A is Task 53 and proposal B is Task 54.
- **Still not verified:** an unattended scheduled run that publishes and posts (Task 53), and the message and the public report of a failed night.

---

## Handoff (worker, round 1, 2026-12-23)

**Status:** `NEEDS-OWNER`. The first three criteria are met. The owner's sign-off is missing, and the "Verification" box stays open because one piece of evidence, that a Slack message arrived, comes from the owner and not from this run (section 3).

Checked on `main` at `3d8d0fc`, from branch `chore/C6-checkpoint`. The suites ran in GitHub Actions; none was run locally.

### 1. Pull request pipeline: green and required

| Run of `pr.yml` | Result |
|---|---|
| [51294342785](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51294342785), push to `main`, `3d8d0fc` | All 8 jobs passed, 3 min 33 s |
| [51293410704](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51293410704), last commit of PR #81 | All 8 jobs passed, 4 min 21 s |
| [51293241071](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51293241071), push to `main`, `a856a7b` | Passed, 3 min 42 s |

- **Required:** ruleset 29684569 "Protect main" is active on `main`. It requires a pull request, the check `pr-gate` from GitHub Actions, and a branch that is up to date. It allows only squash merges, and forbids force pushes and deletion. Nobody can bypass it (`bypass_actors` is empty).
- **Goes red when it should:** on Dependabot's PR #44 (TypeScript 7), run 51252691739, `frontend` failed and so did `pr-gate`. No merge was attempted against the rule.
- **Not all recent runs are green:** four of the last 14 were cancelled, all on pull request branches (`pr.yml` cancels a run when a newer commit arrives), and the one above failed.

### 2. Nightly: green on a manual run

Started for this checkpoint with `gh workflow run nightly.yml --ref main`: [51294499773](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51294499773), commit `3d8d0fc`, 3 min 39 s. All 9 jobs passed, `publish-report` and `notify-slack` included.

| Layer | Run | Passed | Failed | Flaky | Skipped |
|---|---:|---:|---:|---:|---:|
| Unit (frontend) | 177 | 177 | 0 | 0 | 0 |
| Unit (backend) | 139 | 139 | 0 | 0 | 0 |
| Integration | 227 | 227 | 0 | 0 | 0 |
| Contract | 29 | 29 | 0 | 0 | 0 |
| API E2E | 39 | 39 | 0 | 0 | 0 |
| UI E2E | 15 | 15 | 0 | 0 | 0 |
| **Total** | **626** | **626** | **0** | **0** | **0** |

| Gate | Result | Threshold |
|---|---|---|
| Backend lines | 97.9% (279 of 285) | 80% |
| Backend branches | 87.5% (70 of 80) | 70% |
| Mutants killed in `domain` and `service` | 90% (70 of 78); the other 8 have no coverage | 80% |
| Frontend lines | 97.26% | 80% |

**Scheduled run** [51273134268](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51273134268), the only one so far, on `8e8206c`: the same 626 cases passed. Two limits:
- It neither published nor posted. `publish-report` was skipped, and the log says "SLACK_WEBHOOK_URL is not set": the secret was created about an hour later.
- It started at 07:10 UTC, six hours after the scheduled 01:07 (section 5).

### 3. Report and Slack

- **Live site:** <https://carlosolles.github.io/vinyl-shop-qa-showcase/> now names commit `3d8d0fc` and run 51294499773. The Allure report and the pyramid page both show 626 cases, all passed. The site is public, uses HTTPS and is deployed by the workflow.
- **History:** the public `history.jsonl` had 4 runs before the nightly and has 5 after it, the 4 earlier ones included. It is identical to the artifact `allure-history` (same SHA-256). One test opened in the browser shows its 4 earlier results.
- **Slack, sent in this run:** the log of `notify-slack` says "Posted to Slack.", with the links to the public report and to the run. The script fails if Slack rejects the message.
- **Slack, received:** confirmed by the owner in chat on 2026-12-23, with a screenshot, for the earlier nightly 51289711063. The worker has no access to Slack and did not see any message.

### 4. Traceability, triage guide and bug log

- **Traceability:** a throwaway script compared `docs/traceability.md` with the repository and with issues #8 to #12 as they are now.
  - The 45 scenario names are the same in the document and in the issues.
  - All 178 references (160 different tests in 33 files) point to a test that exists with that name.
  - The count per story and layer matches the summary table.
  - The script does not judge whether each test proves its scenario.
- **Triage guide:** its five labels exist in GitHub, its categories and fields match the bug report form, and the artifacts it names were uploaded by this nightly. The test files in its commands exist; the commands were not run. The guide has not been used on a real failure yet: no issue has the label `bug` or `flaky`.
- **Bug log:** in place, with no entries. That is expected, because v1 has no injected bugs.
- **Also checked:** 0 open Dependabot alerts and 0 open secret-scanning alerts.

### 5. Not verified, and proposed tasks

**Not verified**
1. A scheduled run that publishes the report and posts to Slack without anyone starting it. The next scheduled run will be the first with both configured.
2. A message about a failed night arriving in the channel, and a published report with failed tests. The two nightlies since the webhook was created, and every run in the public history, were green.
3. That this checkpoint's own message (run 51294499773) arrived. Only the owner can see it.

**Proposed tasks** (neither affects today's results)
- **A. Check when the nightly really starts (LOW).** `docs/test-strategy.md` says it "starts shortly after 02:00 in Madrid", but the only scheduled run started at 08:10. One run is not a pattern, so look at several nights, then correct the sentence or change the time. The same task can close point 1.
- **B. Check the traceability references automatically (LOW, optional).** The document says that nothing checks them, so a renamed test would leave a broken reference unnoticed. A small script in `pipeline-checks` could do what was done by hand here.

### Owner question (round 1)

**Do you sign off C6 (Phase 1 complete)?** Please give your name and the date for the card, and say whether the Slack message of run 51294499773 arrived (about 10:13 in Madrid, commit `3d8d0fc`).

- **1. Sign off now, and add tasks A and B to the backlog (recommended).** Phase 2 can be planned. The criteria ask for a manual run, and that is proven; the first unattended run is followed up in task A.
- **2. Sign off now, without new tasks.** The sentence about the start time stays as it is, and nobody is assigned to check the first unattended run.
- **3. Wait for the next scheduled run.** Sign off once it has published and posted by itself. Phase 2 waits at least until tomorrow.

### Skills used

- ci-cd-and-automation: its verification list (gates present, failures block the merge, secrets outside the code) guided sections 1 and 2.
- documentation-and-adrs: its check for documents that no longer match the code led to section 4 and to proposal A.

Considered and not invoked: test-driven-development (no behaviour or test changed); browser-testing-with-devtools (one look at the public report was enough).

**Files changed:** this card only. It stays in `In Progress` until the owner answers. **Documentation:** no other change; the outdated sentence is proposal A, because a checkpoint does not fix gaps.

**Outside the repository:** the manual nightly posted one message to Slack and republished the public report. No setting or secret was changed.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/83 (do not merge before the owner answers).

## Review (round 1, 2026-12-23)

**Verdict: APPROVED.** No blocking findings. Reviewed at `3385f26`. No suite was run locally: only cards and the plan change.

**Checked again, independently of the handoff**
- **Sign-off:** the quoted answer matches the owner's message in chat, which also says that the Slack message arrived. The screenshot of 10:13 names commit `3d8d0fc`.
- **Runs:** the conclusions, commits, triggers and jobs of the seven runs cited are as written, including the skipped `publish-report` and "SLACK_WEBHOOK_URL is not set" of the scheduled run, and `pr-gate` failing on PR #44.
- **Ruleset 29684569:** active, `pr-gate` required from GitHub Actions, branch up to date, squash only, no bypass.
- **Nightly 51294499773:** 626 of 626 in its log, by layer as in the table. Coverage (279 of 285 lines, 70 of 80 branches, frontend 97.26%) and mutation (70 of 78) match its log and its JaCoCo report.
- **Published site:** names that commit and run; its history has 5 runs. Pages is public, over HTTPS, deployed by the workflow.
- **Traceability:** a separate script found 45 scenarios and 178 references (160 tests, 33 files), all with a file that contains that test name.
- **Labels and alerts:** the five triage labels exist; 0 open Dependabot and secret-scanning alerts.
- **Tasks 53 and 54:** they match proposals A and B, and the sentences they want to correct are in the documents today.

**Not checked again:** the scenario names against the issues, the counts of the summary table, and the hash of the history file.

**FYI:** the handoff says "this card only" and "stays in `In Progress`". That was true before the sign-off, which added Tasks 53 and 54 and `tasks/plan.md`.

**Skill record:** present, with evidence, and suited to a change without code. **Skills used in this review:** code-review-and-quality (preloaded), documentation-and-adrs.
