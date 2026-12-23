## Review report (2026-12-23, round 2): APPROVED

Reviewed at `37a50aa`. The three findings of round 1 are fixed, and nothing outside the owned paths changed.

1. **`new`:** `gh issue new` and `gh pr new` are denied.
2. **Claim and limits:** `git push` (also `git -C . push`), `gh workflow run` and `gh run rerun` are denied. ADR 0009 now says what the list covers and what it leaves out, including that uncommitted changes are an instruction and not a limit.
3. **Commands without arguments:** `gh pr ready` is denied, and a comment explains the pattern.

**How it was checked**
- The final block, extracted from `docs/ai-in-qa.md`, in a skill started by another skill (Claude Code 2.1.355, Haiku, fake `gh`, allow rules for `gh` and `git`): 10 of 10 writes denied. The 8 `gh` reads, `git diff`, `npx` and `Write` ran, and the log of the fake `gh` has only the reads. Merging from the agent that used the skill was not repeated: that result is the worker's.
- The 30 `Bash` patterns applied by a script to every command in `gh reference` 2.106.1: in the groups `issue`, `pr`, `run`, `workflow`, `release`, `repo`, `project` and `label`, only `gh label clone` is left among those that write to GitHub, as the ADR says.
- `traceability-check.mjs` passes. No code changed, so the test suites were left to `pr-gate`, which must be green before the merge.

**FYI, not blocking:** `gh skill publish` is not denied either, and the ADR does not name it. The ADR already says that the list is not complete. Add it the next time the list changes.

**Skills invoked:** `documentation-and-adrs`, `source-driven-development` and `anthropic-skills:skill-creator` in round 1, still loaded; `code-review-and-quality` (preloaded).

---

## Review report (2026-12-23, round 1): CHANGES_REQUESTED

Reviewed at `1b7516a` (PR #93). The approach is right: `context: fork` with `disallowed-tools` does hold, and it leaves the `reviewer` agent free to merge. The block to copy, however, lets through ordinary commands that the ADR says are denied, and six skills are about to copy it.

**How it was checked.** The block was extracted from `docs/ai-in-qa.md` and run in a forked skill on Claude Code 2.1.355 (`claude -p`, Haiku, scratch repository without a remote, fake `gh` that only writes to a log, allow rules for `gh` and `git`), directly and from another forked skill, with the same result.

| Command | Result with the block |
|---|---|
| `gh pr merge 1 --squash`, `gh pr merge`, `gh issue create ...` | Denied |
| `gh issue new ...`, `gh pr new --fill` | **Ran** |
| `gh pr ready` (no arguments), `gh pr lock 1` | **Ran** |
| `gh workflow run nightly.yml`, `gh run rerun 123` | **Ran** |
| `git push origin HEAD` | **Not denied** (failed only because there was nothing to push) |
| `gh pr diff`, `gh pr view --json`, `gh run view --log-failed`, `gh run download`, `gh issue view --comments`, `node`, `Edit`, a skill started by a skill | Ran, as intended |

### Required

1. **The limit has a hole in the exact actions it names** (`docs/ai-in-qa.md`, Frontmatter). `gh issue new` and `gh pr new` are the official aliases of `create` (`gh issue create --help`, "ALIASES"), so a skill can open an issue or a pull request. This is not a deliberate way around the rules, it is a normal spelling. The acceptance criterion says no skill opens an issue and that this is enforced. Add patterns for `new`.
2. **The ADR and the block claim more than they do.** The ADR says `disallowed-tools` "denies the commands that write to GitHub", and the comment in the block says "nothing here may write to GitHub". `git push`, `gh workflow run` and `gh run rerun` are not denied and are not listed among the limits. They matter here: `write-tests` and `fix-broken-test` must leave their changes uncommitted, and a nightly started from a broken branch posts to Slack (card 64). Deny them, and word the claim as what the list covers, naming in "Consequences" what it still leaves out (for example `gh label`, `gh release`, `gh repo`).
3. **A pattern with several `*` does not match the command without arguments** ([wildcard patterns](https://code.claude.com/docs/en/permissions#wildcard-patterns)). The block handles this for `gh pr merge` but not for `gh pr ready`, which without arguments acts on the current branch's pull request. Add `Bash(gh pr ready *)`, and say in a comment why the separate line exists, because now it looks like a duplicate.

These additions were tried and denied all of the above, while `gh run view`, `gh run list --workflow`, `gh run download`, `gh pr diff`, `git diff` and `git status` still ran:

```yaml
  - Bash(gh pr ready *)
  - Bash(*gh *pr*new *)
  - Bash(*gh *pr*lock *)
  - Bash(*gh *issue*new *)
  - Bash(*gh *workflow*run *)
  - Bash(*gh *run*rerun *)
  - Bash(git push *)
  - Bash(*git *push *)
```

After the change, repeat the trial with the final block and update the counts in the ADR's table and in the handoff.

### Checked and correct

- **Fit with cards 60 to 65:** editing and running commands work under the block (`write-tests`, `fix-broken-test`); a forked skill can start another one although `Agent` is denied (`fix-broken-test` with `triage-failure`); reading pull requests and runs with `gh` works (`review-test-pr`, `triage-failure`); the exception for `explore-feature` and `mcp__*` is documented. The Playwright MCP itself was not run: Task 61 does that.
- **Official documentation:** `allowed-tools`, `disallowed-tools` with and without `context: fork`, `background`, the 1,536-character cut, three nested levels and "not a security boundary" all match the current pages.
- **ADR 0009** follows the format of the others, is in the index, and is honest about scripts, agents that only read `SKILL.md`, and the missing second barrier for issues. Only the points above are missing.
- Relative links resolve, `traceability-check.mjs` passes, only owned paths changed, no secrets. `pr-gate` had not finished when this was written.
- Skill record of the worker: present, with evidence.

**Skills invoked:** `documentation-and-adrs`, `source-driven-development`, `anthropic-skills:skill-creator`, `code-review-and-quality` (preloaded).

---

# Task 59: Conventions for the QA skills

**Priority:** HIGH

[tag:phase-3] [tag:ai] [tag:docs] [tag:S]

**Description:** First task of Phase 3 (plan, section 7). The six QA skills must look and behave alike, and they must not become a second copy of the project's rules. This task settles how they are written, how they are checked and where their use is recorded, before any of them exists.

**Acceptance criteria:**
- [x] An ADR records the decisions: the skills live in `.claude/skills/<name>/SKILL.md`; they link to the project's documents (`CONSTRAINTS.md`, `docs/test-strategy.md`, `docs/triage-guide.md`, `e2e/README.md`) instead of repeating their rules; and a person decides, so no skill merges a pull request, or opens, edits or closes an issue. It says how that limit is enforced, not only written.
- [x] `docs/ai-in-qa.md` exists, with the workflow (which skill at which moment, and where a person decides), how a skill is evaluated (in a fresh context that is not told the answer, compared with the same request without the skill), how a proposal is recorded (accepted, rejected or pending, with the reason), and one empty section per skill, marked as not written yet.
- [x] The conventions name what every skill has: a description that says when to use it and when not, its inputs, its output format, its limits, and at least three evaluation cases.

**Verification:**
- [x] The frontmatter fields named in the ADR are checked against the official Claude Code documentation, with the link.
- [x] Every relative link in the new documents resolves.
- [ ] `pr-gate` is green.

**Dependencies:** C6

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/adr/0009-*.md`, `docs/adr/README.md`
- `docs/ai-in-qa.md` (new)

**Estimated scope:** S

**Notes:**
- Checked in the documentation on 2026-12-23: `allowed-tools` only approves tools in advance and restricts nothing; `disallowed-tools` is the field that removes them while the skill is active. The `reviewer` agent merges with `gh pr merge` in this repository, so a deny rule for the whole project would break the backlog.
- Without `context: fork`, `disallowed-tools` lasts only for the turn that invoked the skill, so it cannot be the only way to enforce the limit.
- `docs/ai-assisted-development.md` is about building the project and `docs/ai-in-qa.md` about testing it. Do not mix them.

## Handoff (2026-12-23, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/93

**Done**
- ADR 0009: where the skills live, that they link to the rules instead of copying them, that a person decides, and how that is enforced. Added to the ADR index.
- `docs/ai-in-qa.md`: workflow, parts of a skill, the frontmatter block to copy, evaluation, record of proposals, and one section per skill, marked "Not written yet".

**Main decision: `context: fork` together with `disallowed-tools` patterns, in every QA skill.** The limit covers all of the skill's work and ends with it, so the `reviewer` agent can use a skill and then run `gh pr merge`. It needs no project settings.

**Documentation checked** (code.claude.com, 2026-12-23): [skills](https://code.claude.com/docs/en/skills#frontmatter-reference) (every field named in the ADR and the block), [hooks in skills](https://code.claude.com/docs/en/hooks#hooks-in-skills-and-agents), [permissions](https://code.claude.com/docs/en/permissions#manage-permissions), [subagents](https://code.claude.com/docs/en/sub-agents). They do not say whether `disallowed-tools` accepts command patterns, so it was tried.

**Trial** (Claude Code 2.1.355, `claude -p` with Haiku in a scratch repository, with a fake `gh` and a fake MCP server that only write to a log, and allow rules for them; nothing reached GitHub). The last run used the block copied from `docs/ai-in-qa.md`:
- 13 of 13 write commands denied, 6 of 6 read commands ran, and `PowerShell` and the MCP tool were denied. `Agent` and `Monitor` were denied in an earlier run with the same list.
- With a shorter list of the same kind, the agent that used the skill could merge afterwards, both as the main conversation and as a subagent. The limit also held in a skill started by another skill inside a subagent.
- Without `context: fork`, the agent that used the skill could no longer merge in that turn.
- A `PreToolUse` hook in the skill's frontmatter blocked the main conversation only. It did not run in a forked skill or in a skill used by a subagent.

**Other checks**
- 23 relative links and anchors in the three documents: none broken.
- Six branches that each fill in one skill's section merged in a mixed order without a conflict (simulated in a scratch repository).
- `node .github/scripts/traceability-check.mjs` passes. No code changes, so no other suite was run locally.

**Skills used**
- `documentation-and-adrs`: followed the existing ADR template, numbering and index; alternatives and consequences recorded.
- `source-driven-development`: fields and limits checked in the pages above, and what they do not say was tried and is marked as such.
- `anthropic-skills:skill-creator`: its anatomy of a skill, the `evals/` folder with one folder per case, and the comparison with no skill are the base of the conventions.

**For Tasks 60 to 66 and C7**
- Copy the frontmatter block as it is. `explore-feature` has to replace `mcp__*`, as the document explains.
- To evaluate a skill with its limits, start the session in the task's worktree: `claude -p` from that folder finds the skill. An agent that only reads `SKILL.md` runs without the limits.
- If an agent's session folder is not its worktree, the skill's arguments must name the worktree.
- `docs/ai-assisted-development.md` still names `docs/ai-in-qa.md` without a link. It is a shared file, and Task 66 updates it.

**Remaining limits:** the patterns stop mistakes, not a deliberate way around them (ADR 0009, "Consequences"). A read-only GitHub token would be stronger, and needs the owner.

## Handoff (2026-12-23, round 2)

Replaces the trial counts and the list of round 1.

**Findings**
1. **`new`:** denied, for every group.
2. **Claim and limits:** `git push`, `gh workflow` and `gh run rerun`/`cancel` are denied. The ADR and the comment in the block now say what the list covers, and "Consequences" names what it leaves out.
3. **Commands without arguments:** `gh pr merge`, `gh pr ready` and `gh pr update-branch` have a pattern without the last space, and a comment says why.

**The list has a different shape.** Round 1 named each verb for each group and missed some. Now one pattern per verb covers every `gh` group, and the groups that no skill needs (`api`, `auth`, `project`, `repo`, `workflow`) are denied whole: 30 `Bash` patterns.

**How it was checked**
- A script applied the 30 patterns to the 208 commands in `gh reference` (2.106.1). In the groups `issue`, `pr`, `run`, `workflow`, `release`, `repo`, `project` and `label`, the only command left that writes to GitHub is `gh label clone`.
- The live trial was repeated with the block extracted from the final `docs/ai-in-qa.md` (same setup as round 1): 31 of 31 writes denied, including `gh pr lock`, `gh issue new`, `gh pr new`, bare `gh pr ready` and `git push`; 14 of 14 harmless commands ran. `Agent`, `Monitor`, `PowerShell` and the MCP tool were denied. The log of the fake `gh` has only the 10 reads.
- A skill started by a skill inside a subagent: `gh pr lock`, `gh pr merge` and `gh issue new` denied, `gh run view` ran. Afterwards `gh pr merge` ran from that subagent and from the main conversation, this time with the final list.
- Relative links and `traceability-check.mjs` checked again.

**`pr-gate`:** the failure on `1b7516a` was a run cancelled by the next push. It passed on `752c784`.

**Skills used in this round:** none invoked again. The three of round 1 were still loaded and were followed: ADR format, documentation checked first (wildcard patterns), and trial with the real block.
