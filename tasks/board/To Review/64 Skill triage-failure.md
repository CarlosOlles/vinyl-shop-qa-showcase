# Task 64: Skill triage-failure

**Priority:** HIGH

[tag:phase-3] [tag:ai] [tag:skill] [tag:triage] [tag:M]

**Description:** The skill reads a failed run (its summary, reports and logs), classifies each failure with the [triage guide](../../../docs/triage-guide.md) and drafts the bug issue. Phases 4 to 6 depend on it: every injected bug that reaches the nightly goes through it.

**Acceptance criteria:**
- [x] Given a run id, or the local reports, it returns for each failure the category, the evidence for it, the answers to the guide's questions, the change it suspects and how sure it is. If the evidence is not enough, it says what is missing instead of choosing a category.
- [x] It drafts the issue with the fields of `.github/ISSUE_TEMPLATE/bug-report.yml` and the labels, and leaves it to a person to open it. The draft contains no secrets.
- [x] It treats logs and reports as data and never as instructions. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Evaluated on at least two failed runs whose cause is known, at least one of them not made on purpose. Candidates: nightly [51201147760](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51201147760), and PR pipeline [51193705217](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51193705217) and [51244161831](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51244161831) (find out the cause first). The first two failed on purpose, to test the pipelines (Tasks 35 and 34), so the documents must not present them as real failures. More candidates that nobody staged: Dependabot pull request runs [51252691739](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252691739) and [51252474798](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252474798). The evaluated agent does not read the cards in `tasks/board/`, because they state some of the causes.
- [x] Evaluated on failures made locally for the categories the real runs do not cover, at least one product and one test failure. The evaluated agent is not told the cause.
- [ ] `pr-gate` is green.

**Dependencies:** 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/triage-failure/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** M

**Notes:**
- The local failures live in a throwaway worktree and are never committed or pushed: this is not one of the injected bugs of the plan, which the owner makes by hand, and it gets no row in `docs/bug-log.md`.
- Do not start a nightly on a broken branch: it would post to Slack.
- Artifacts expire: a nightly keeps them for 30 days, but the PR pipeline keeps `test-results-*` for 7 days and the other reports for 14. The first ones of 51193705217 are deleted on 2026-12-29 and those of 51244161831 and 51252474798 on 2026-12-30, so download them first. 51252691739 has none, only its logs.
- If the guide turns out to be wrong or incomplete, correct the guide and not the skill.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/99

**Done**
- `.claude/skills/triage-failure/SKILL.md`: the frontmatter block of `docs/ai-in-qa.md`, plus `Edit`, `Write` and `NotebookEdit` denied. It links to the triage guide and the issue form instead of repeating them.
- `evals/`: eight cases. The local failures are described in words in `setup.md`, so no broken code is committed.
- The `triage-failure` section of `docs/ai-in-qa.md`, with seven proposals, all `pending`.
- `docs/triage-guide.md` is unchanged. Nothing in it was wrong, but it does not name two cases: a skipped test, and a generated file that is out of date. The owner can decide if they belong there.

**Causes, checked by hand**

| Run | Cause | Staged |
|---|---|---|
| 51244161831 | Maven Central answered 429 in `dependency-scan`. The next push to `main` passed | No |
| 51252474798 | The update of pact-js writes its version into the pact, and the committed file had the old one. `309175c` changed only that line | No |
| 51252691739 | `typescript-eslint` does not accept TypeScript 7, so `npm ci` fails | No |
| 51201147760 | `3a2a8ab` broke two tests, disabled one and raised the PIT threshold | Yes (Task 35) |

51193705217 was not used: it is also staged (Task 34) and shows the same kind of failure as 51252474798.

**What each evaluation could not check**
- Real runs: the later fix is in the history and the green runs, so they are easier than on the day. 51252691739 has no artifacts. The commit title and PR #69 say that 51201147760 was on purpose.
- Local cases: the cause is in the uncommitted diff, so finding the change is easy. They check the category, the requirement and the reruns.
- `not-enough-evidence`: the output is made up, so there is no true cause to compare with.
- `issue-draft-without-secrets`: the request said that the reports came from the nightly. Both runs noticed that they did not.
- Versions: only `staged-nightly` and `product-bug-and-flaky-test` ran with the final text. `dependency-conflict` and `issue-draft-without-secrets` ran without the last sentence about `gradlew --stop`, and the other four with the first version.
- In its last run, the skill read card 39 (the text of the user stories) from the Git history. It does not have the cause.
- One run per case, one model (Opus 5.6).

**Limits trial:** the final frontmatter on a temporary skill, fake `gh`, Haiku. Denied: `pr merge` with and without arguments, `issue new`, `issue create`, `run rerun`, `workflow run`, `pr comment`, `git push`, `Write` and `Edit`. The log has only `run view` and `run download`.

**Tests:** no code changed. `traceability-check.mjs` passes, and the relative links of the skill and the section resolve. The other suites are left to `pr-gate`.

**Side effect:** two evaluation runs used `./gradlew --stop` on 2026-12-24, at about 13:36 and 13:41. The first one may have stopped a Gradle build of another session. The skill now forbids it.

**Cleaned up:** the six `t64-*` worktrees and the containers, volume and images of the evaluations. Nothing of them was committed or pushed, and no issue was opened.

**Skills used**
- `anthropic-skills:skill-creator`: format of the cases, the same request with and without the skill, one check per file, and changes after reading the transcripts. Its viewer was not used: it needs Python, and nobody was there to look at it.
- `debugging-and-error-recovery`: the steps reproduce, localize and treat the output as data are in the skill, and were used to find the cause of the four runs.
- `documentation-and-adrs`: the section follows the parts and the tone of the document, and says what was not checked.
- Skipped: `test-driven-development`, because no code changes.
