# Task 59: Conventions for the QA skills

**Priority:** HIGH

[tag:phase-3] [tag:ai] [tag:docs] [tag:S]

**Description:** First task of Phase 3 (plan, section 7). The six QA skills must look and behave alike, and they must not become a second copy of the project's rules. This task settles how they are written, how they are checked and where their use is recorded, before any of them exists.

**Acceptance criteria:**
- [ ] An ADR records the decisions: the skills live in `.claude/skills/<name>/SKILL.md`; they link to the project's documents (`CONSTRAINTS.md`, `docs/test-strategy.md`, `docs/triage-guide.md`, `e2e/README.md`) instead of repeating their rules; and a person decides, so no skill merges a pull request, or opens, edits or closes an issue. It says how that limit is enforced, not only written.
- [ ] `docs/ai-in-qa.md` exists, with the workflow (which skill at which moment, and where a person decides), how a skill is evaluated (in a fresh context that is not told the answer, compared with the same request without the skill), how a proposal is recorded (accepted, rejected or pending, with the reason), and one empty section per skill, marked as not written yet.
- [ ] The conventions name what every skill has: a description that says when to use it and when not, its inputs, its output format, its limits, and at least three evaluation cases.

**Verification:**
- [ ] The frontmatter fields named in the ADR are checked against the official Claude Code documentation, with the link.
- [ ] Every relative link in the new documents resolves.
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
