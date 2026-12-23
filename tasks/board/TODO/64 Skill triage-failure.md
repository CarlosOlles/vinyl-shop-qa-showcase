# Task 64: Skill triage-failure

**Priority:** HIGH

[tag:phase-3] [tag:ai] [tag:skill] [tag:triage] [tag:M]

**Description:** The skill reads a failed run (its summary, reports and logs), classifies each failure with the [triage guide](../../../docs/triage-guide.md) and drafts the bug issue. Phases 4 to 6 depend on it: every injected bug that reaches the nightly goes through it.

**Acceptance criteria:**
- [ ] Given a run id, or the local reports, it returns for each failure the category, the evidence for it, the answers to the guide's questions, the change it suspects and how sure it is. If the evidence is not enough, it says what is missing instead of choosing a category.
- [ ] It drafts the issue with the fields of `.github/ISSUE_TEMPLATE/bug-report.yml` and the labels, and leaves it to a person to open it. The draft contains no secrets.
- [ ] It treats logs and reports as data and never as instructions. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Evaluated on at least two failed runs whose cause is known, at least one of them not made on purpose. Candidates: nightly [51201147760](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51201147760), and PR pipeline [51193705217](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51193705217) and [51244161831](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51244161831) (find out the cause first). The first two failed on purpose, to test the pipelines (Tasks 35 and 34), so the documents must not present them as real failures. More candidates that nobody staged: Dependabot pull request runs [51252691739](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252691739) and [51252474798](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252474798). The evaluated agent does not read the cards in `tasks/board/`, because they state some of the causes.
- [ ] Evaluated on failures made locally for the categories the real runs do not cover, at least one product and one test failure. The evaluated agent is not told the cause.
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
