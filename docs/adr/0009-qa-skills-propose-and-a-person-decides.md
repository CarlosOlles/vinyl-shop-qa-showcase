# ADR 0009: QA skills link to the project's rules, and a person decides

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** plan section 7, [ADR 0002](0002-fast-pr-suite-and-full-nightly-regression.md), [AI in QA](../ai-in-qa.md), Tasks 59–66, C7

## Context

Phase 3 adds six Claude Code skills for QA work: `story-to-test-cases`, `explore-feature`, `write-tests`, `review-test-pr`, `triage-failure` and `fix-broken-test`. Three things have to be settled before the first one is written:

- **Where the rules live.** The project already has them, in `CONSTRAINTS.md`, the test strategy, the triage guide and `e2e/README.md`. Six skills with their own copy would soon disagree with them.
- **Who decides.** The plan says that no skill merges a pull request or closes an issue. A sentence in a skill is only a request to the model, and a failed log or an issue can contain text that asks for something else.
- **What must keep working.** The `reviewer` agent merges approved pull requests in this repository with `gh pr merge`, and the owner has allowed that command. It may also use `review-test-pr` just before it merges.

## Decision

1. **Each skill is a folder `.claude/skills/<name>/` with a `SKILL.md`**, versioned with the code it is about.
2. **A skill links to the project's documents and does not repeat their rules.** It says which document to read for which step. If a rule is wrong, the document is corrected, not the skill.
3. **A skill proposes and a person decides.** No skill merges a pull request, or opens, edits, comments on or closes an issue or a pull request. No skill pushes, or starts or repeats a pipeline run. It returns a proposal or, for `write-tests` and `fix-broken-test`, uncommitted changes in the working copy.
4. **Claude Code enforces that limit through two frontmatter fields, used together in every QA skill:**
   - `context: fork` runs the skill in its own subagent.
   - `disallowed-tools` denies a list of commands and tools. The list covers every `gh` command (2.106.1) that changes an issue, a pull request, a run, a workflow, a release or a repository, plus `git push`, `gh api`, and the tools that could run any of them another way. "Consequences" says what it leaves out.

The exact block to copy, the other fields and the format of the output are in [AI in QA](../ai-in-qa.md#how-a-skill-is-written).

### Why these two fields

The official documentation ([frontmatter reference](https://code.claude.com/docs/en/skills#frontmatter-reference), [pre-approve tools for a skill](https://code.claude.com/docs/en/skills#pre-approve-tools-for-a-skill), read on 2026-12-23) says:

- `allowed-tools` only approves tools in advance. Claude can still call the ones that are not listed, so it limits nothing. The QA skills do not use it.
- `disallowed-tools` denies calls while the skill is active. Without `context: fork` that lasts for the rest of the turn; with it, it applies to the calls of the skill's subagent, so it covers all of the skill's work and nothing after it.

The documentation does not say whether `disallowed-tools` accepts patterns such as `Bash(gh pr merge *)`, so this was tried on Claude Code 2.1.355 on Windows, with a fake `gh` that only wrote to a log and allow rules for `gh` and `git`:

| What was tried | Result |
|---|---|
| 31 commands that write, from a skill with the block: merge, `create` and its alias `new`, `ready` and `merge` without arguments, `lock`, `review`, `workflow run`, `run rerun`, `git push` and others, also with `-R`, after `&&`, inside `sh -c` and as `gh.exe` | All denied, although allow rules matched most of them |
| 14 commands that are harmless: 10 that read with `gh` (such as `gh run view`, `gh run download`, `gh pr diff` and `gh pr list --state merged`), `git status`, `git diff`, `git log` and an `echo` whose text looks like a write | All ran |
| The `Agent`, `Monitor` and `PowerShell` tools and a tool of an MCP server, from a skill with the block | Denied, although allow rules matched `PowerShell` and the MCP tool |
| A skill started by a subagent, and by another skill inside that subagent | Its merge, `gh pr lock` and `gh issue new` were denied |
| `gh pr merge` from the agent that had just used the skill | Ran, so the `reviewer` agent can use a skill and then merge |

**Added on 2026-12-24 (Task 66).** The list missed `gh skill publish`, which creates a release, so `gh skill` is now denied as a whole. A script checked the pattern against the commands of `gh skill`. The trial above was not repeated with it.

## Alternatives considered

- **Only write the limit in `SKILL.md`.** Kept as an explanation, but nothing stops the model from ignoring it.
- **A deny or ask rule for the whole project** in `.claude/settings.json`. Deny and ask rules win over allow rules ([permissions](https://code.claude.com/docs/en/permissions#manage-permissions)), so either one for `gh pr merge` would stop the `reviewer` agent.
- **`disallowed-tools` without `context: fork`.** It ends with the turn, and until then it also limits whoever used the skill: in the same trial, an agent that used such a skill could no longer merge.
- **A `PreToolUse` hook in the skill's frontmatter.** In the trial it blocked the main conversation, but it did not run in a skill with `context: fork` or in a skill used by a subagent. These are the cases that matter here.
- **A custom agent without a shell** for the skills to run in. The strongest limit inside Claude Code, but `triage-failure` has to read runs with `gh`, and `write-tests` has to run tests.
- **A read-only GitHub token for the skills.** GitHub itself would refuse the write. It needs a second credential that the owner creates and keeps, which is too much for one person's repository today. It is the next step if a skill ever runs without anybody watching, for example in GitHub Actions.

## Consequences

- The limit does not depend on the permission settings of whoever clones the repository, and it does not change how the project is built.
- **It stops mistakes, not an attacker.** The rules match the text of a command, and the documentation says they [are not a security boundary](https://code.claude.com/docs/en/permissions#bash-rule-limits): a script written to a file and then run could still call GitHub. For merges there is a second barrier: the ruleset on `main` accepts only pull requests with a green `pr-gate`. For issues there is none.
- **The list names what is denied, so it is not complete.** It leaves out `gh label clone`, and the commands for the user's own account and machine, such as `gh gist rename`, `gh ssh-key add`, `gh codespace` and `gh extension install`. It does not deny `git commit`, which stays local: that the changes are left uncommitted is an instruction, not a limit. A new `gh` command is not covered until somebody adds it.
- The limit exists only when Claude Code runs the skill. An agent that is given the path of `SKILL.md` to read gets the instructions without the limit.
- A forked skill does not see the conversation, so everything it needs has to be in its arguments, and it cannot ask a question halfway: it returns its open questions with the result.
- A few harmless commands are denied too, when their text looks like a write. The cost is one refused call.
- The block is copied into six files, because a skill cannot include another file's frontmatter. A change to it has to be made in all of them. C7 checks that the limits hold.
- Forks count towards the limit of three nested levels of subagents ([subagents](https://code.claude.com/docs/en/sub-agents#let-subagents-spawn-their-own-subagents)). A worker that uses `fix-broken-test`, which uses `triage-failure`, reaches it.
