# Task 73: Regenerate the pact when pact-js is updated

**Priority:** LOW

[tag:phase-3] [tag:docs] [tag:contract] [tag:XS]

**Description:** The library writes its version into the committed pact, so a pull request of Dependabot that updates `pact-js` fails in the `contract` job until somebody generates the file again ([run 51252474798](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51252474798)). From `triage-failure-4` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [ ] The section "Contract testing" of `docs/test-strategy.md` says why the job fails after such an update, how to recognise it (only the version line of the pact differs) and what to run.
- [ ] A comment next to the npm updates in `.github/dependabot.yml` points to that section.
- [ ] If more than the version line differs, the text says to treat it as a real change of the contract.

**Verification:**
- [ ] The command in the text, run with another version of `pact-js` in a temporary worktree, changes only the version line, and the `contract` checks then pass.
- [ ] `pr-gate` is green.

**Dependencies:** 28, 34

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`
- `.github/dependabot.yml` (comment only)

**Estimated scope:** XS

**Notes:**
- The proposal was to write it down or to automate it. Writing it down is enough: a workflow that commits to the pull requests of Dependabot would need permission to write, for something that takes one command.
