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
