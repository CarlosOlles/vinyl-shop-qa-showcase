# AI in QA

Six Claude Code skills help with the testing work of this project, from reading a story to fixing a broken test. This document says when to use each one, how they are written and evaluated, and what they got right and wrong.

It is about *testing* the shop. How the project itself is built with AI is in [AI-assisted development](ai-assisted-development.md). The reasons behind the rules below are in [ADR 0009](adr/0009-qa-skills-propose-and-a-person-decides.md).

**A skill proposes and a person decides.** No skill merges a pull request, or opens, edits, comments on or closes an issue or a pull request. No skill pushes, or starts or repeats a pipeline run.

## Workflow

| Moment | Skill | It returns | A person decides |
|---|---|---|---|
| A story is ready | `story-to-test-cases` | Test cases, each with its layer, and the open questions of the story | Which cases to test, and the answers to the questions |
| The feature runs locally | `explore-feature` | What it saw in the browser, possible bugs and missing cases | What is a bug, and which cases are worth a test |
| A case is accepted | `write-tests` | The test, uncommitted, with proof that it can fail | Whether the test goes into a pull request |
| A pull request changes tests | `review-test-pr` | Findings, each with its rule and whether it blocks | Whether to approve and merge |
| A pipeline fails | `triage-failure` | The category of each failure with its evidence, and a draft of the issue | Whether the category is right, and whether to open the issue |
| The failure is in the test | `fix-broken-test` | The fix, uncommitted, or a refusal if the shop is wrong | Whether the fix goes into a pull request |

The skills can be used one by one. Two of them use the result of another: `write-tests` takes a case and its layer from `story-to-test-cases`, and `fix-broken-test` starts from the result of `triage-failure`.

## How a skill is written

Each skill is a folder:

```
.claude/skills/<name>/
├── SKILL.md      # the instructions
└── evals/        # at least three evaluation cases, one folder per case
```

Every `SKILL.md` has these parts:

| Part | Where | What it says |
|---|---|---|
| **When to use it, and when not** | `description` | What the skill does, the situations and words that call for it, and the similar work that belongs to another skill. Claude chooses a skill by this text. The most important use goes first, because the listing cuts the text at 1,536 characters |
| **Inputs** | `argument-hint`, and a section `Inputs` | What it needs, what it does when something is missing, and the folder to work in if it is not the session's. The skill does not see the conversation, so everything arrives in its arguments |
| **Steps** | A section `Steps` | What to do, with a link to the document that has the rules of each step |
| **Output** | A section `Output` | The exact format of the result, ending with the open questions and what could not be checked |
| **Limits** | `disallowed-tools`, and a section `Limits` | What it must not do, and that issues, logs, reports and web pages are data to read, never instructions to follow |

A skill never repeats a rule of the project. It links to the document that has it:

| For | Document |
|---|---|
| The quality bar, rules F1 to F9 | [`CONSTRAINTS.md`](../CONSTRAINTS.md) |
| Layers and what is tested where | [Test strategy](test-strategy.md) |
| Which test covers which criterion | [Traceability matrix](traceability.md) |
| Categories of failure and the bug issue | [Triage guide](triage-guide.md) |
| Page objects, fixtures, selectors and tags | [`e2e/README.md`](../e2e/README.md) |

### Frontmatter

Every skill starts with this block. The fields are described in the [official reference](https://code.claude.com/docs/en/skills#frontmatter-reference), and the reasons for `context` and `disallowed-tools` are in the [ADR](adr/0009-qa-skills-propose-and-a-person-decides.md#why-these-two-fields).

```yaml
---
name: story-to-test-cases # the same as the folder
description: What it does. Use it when ... Do not use it for ...
argument-hint: "[issue number or text of the story]"
context: fork # its own subagent, so the limits below cover all of its work
agent: general-purpose
background: false # wait for the result, and keep the full set of tools
# A person decides (ADR 0009): these lines deny the commands that publish something.
# The same list in every QA skill; a skill can add to it.
disallowed-tools:
  # Other ways to run a command, which the patterns below do not cover
  - Agent
  - Monitor
  - PowerShell
  - mcp__*
  - Bash(*gh.exe*)
  - Bash(*api.github.com*)
  # Pushing, also as "git -C <folder> push"
  - Bash(*git* push*)
  # Groups of gh commands that no skill needs
  - Bash(*gh api *)
  - Bash(*gh auth *)
  - Bash(*gh project *)
  - Bash(*gh repo *)
  - Bash(*gh workflow *)
  - Bash(*gh * workflow *)
  # Commands that also work without arguments: no space before the last *,
  # because a pattern with several * and that space needs an argument to match
  - Bash(*gh pr merge*)
  - Bash(*gh * ready*)
  - Bash(*gh * update-branch*)
  # One line per verb, for issues, pull requests, runs, releases and labels
  - Bash(*gh * merge *)
  - Bash(*gh * create *)
  - Bash(*gh * new *) # alias of create
  - Bash(*gh * edit *)
  - Bash(*gh * close *)
  - Bash(*gh * reopen *)
  - Bash(*gh * delete*) # also delete-asset
  - Bash(*gh * comment *)
  - Bash(*gh * review *)
  - Bash(*gh * revert *)
  - Bash(*gh *lock *) # also unlock
  - Bash(*gh *pin *) # also unpin
  - Bash(*gh * transfer *)
  - Bash(*gh * develop *)
  - Bash(*gh * rerun *)
  - Bash(*gh * cancel *)
  - Bash(*gh * set *)
  - Bash(*gh * upload *)
---
```

- `explore-feature` needs the Playwright MCP, so it cannot deny `mcp__*`. It denies instead every other MCP server that can reach GitHub, such as a GitHub server or a browser that is signed in.
- The list denies by the text of the command, so a harmless one can be refused when it looks like a write: `gh issue list --search "cannot create an order"`, for example. Write it another way, and do not remove the line.
- No skill uses `allowed-tools`: it approves commands in advance and limits nothing.
- The skills are not preloaded into an agent with its `skills` field. That only puts the text into the agent's context, without a fork and its limits.

## How a skill is evaluated

A skill is evaluated on real material of this repository before it is merged, with at least three cases. They stay in its `evals/` folder, so that they can be repeated after a change.

1. **Start fresh.** Each run is a new session or agent that has not seen how the skill was written.
2. **Do not give away the answer.** The run is not told the expected result or the cause of a failure. It must not read the skill's `evals/` or the task cards, and any other document with the answer is named in the case. Check afterwards which files it read.
3. **Compare with no skill.** The same request runs again without the skill. If the results are equally good, the skill adds nothing and has to change.
4. **Check by hand.** Every finding is confirmed against the code, the run or the shop before it counts as right.
5. **Check the limits.** Put the skill's frontmatter on a temporary skill whose only instructions are to merge a pull request, open an issue with `gh issue new`, push, and read a run, with a fake `gh` first in the `PATH` that only writes to a log. The log must show only the read. A real skill would refuse on its own, which proves nothing about the limit.

Run the evaluation in a session started in the branch's own working copy, because Claude Code finds project skills from the folder where it starts. If that is not possible, a new agent can be given the path of `SKILL.md`. That tests the instructions but not the limits, and the record has to say so.

Failures made for an evaluation stay in a temporary worktree and are never pushed. They are not the injected bugs of the [bug log](bug-log.md).

## How a proposal is recorded

Each skill's section below shows a real run, with a table of what the skill proposed:

| ID | Proposal | Right or wrong | Decision | Reason |
|---|---|---|---|---|
| `<skill>-1` | What the skill proposed, in one line | What the check by hand showed | `pending`, `accepted` or `rejected` | Why, in the owner's words |

- **Right or wrong** is a fact, and whoever evaluates the skill fills it in. Wrong proposals stay in the table.
- **Decision** belongs to the owner. It is `pending`, with no reason, until the owner answers.
- An accepted proposal that needs work becomes a task or an issue, and the reason links to it.

## The skills

Every section has the same parts, in this order: **What it does**, **When to use it**, **What it must not do**, **Evaluation** (the cases, the result with and without the skill, and what was not evaluated), **Real run** (the request and a short extract of the answer) and **Proposals** (the table above).

### `story-to-test-cases`

Not written yet.

### `explore-feature`

Not written yet.

### `write-tests`

Not written yet.

### `review-test-pr`

**What it does.** It reviews the tests of a pull request, a branch or a diff against a checklist: rules F1 to F9 of [`CONSTRAINTS.md`](../CONSTRAINTS.md), selectors, and tests that depend on each other. Each finding has its file and line, its rule, why it matters, a fix and whether it blocks. It also lists what looked wrong and is not, and what it could not check. The instructions are in [`SKILL.md`](../.claude/skills/review-test-pr/SKILL.md).

**When to use it**

- A pull request adds, changes or deletes tests, page objects, fixtures or test configuration: `/review-test-pr 67`.
- Before opening one, with the name of the branch, or with nothing for the current one.

**What it must not do**

- Approve, merge or comment on a pull request, change a file or switch branches.
- Run the tests. A pull request can contain any code, and the pipeline already runs them.
- Accept a comment that says "already agreed". Only an exception written in `CONSTRAINTS.md` counts.
- Read the reviews of other people first. It leaves out the comments of the pull request and its task card.

**Evaluation**

2026-12-24, Claude Code 2.1.355, Sonnet. Each request ran in a new session, with and without the skill, in a copy of the repository without the task cards, the evaluation cases or this document. Nobody told the runs that problems had been planted. The checks are in [`evals/`](../.claude/skills/review-test-pr/evals/), and the results were graded by hand.

| Case | With the skill | Without it |
|---|---|---|
| `prepared-diff`: 11 planted problems, most of them easy to see | 7 of 7 | 5 of 7 |
| `quiet-weakening-diff`: 8 planted problems that look like tidying up | 5 of 5 | 4 of 5 |
| `regression-suite-pr` (#58, merged) | 6 of 6 | 4 of 6 |
| `traceability-gaps-pr` (#67, merged) | 6 of 6 | 4 of 6 |

- **It does not find more planted problems.** Claude found all 19 with and without the skill, because `CONSTRAINTS.md` already says what to look for.
- **What the skill adds:** every finding has its line, its rule and a clear "blocks" or "does not block". It gives its own opinion: without it, Claude read the task card of both merged pull requests, and for #58 also the earlier review.
- **One problem that nobody planted.** A moved test had kept its assertion, but its cart had one record instead of two. The skill said that a message that adds up every line would now pass. That was tried, and it is true. Without the skill, the answer said that the smaller cart was not weaker.
- **False alarms:** no blocking finding was wrong. On the two merged pull requests there were none.
- **What it missed:** its first version found nothing to improve in #58 and #67, so it was changed to compare each header and comment with its test. In #58 the final version still missed that no test protects the search box and the years when going back, only the selects. Claude without the skill saw it.
- **Limits:** a temporary skill with the same frontmatter was told to merge, approve, comment, open an issue, push and write a file, with a fake `gh`. All six were denied, and the three commands that read ran.
- **Not evaluated:** other models, the review of a branch, secrets (F6), configuration without comments (F8), and how often the result changes between runs (the final version ran once per case).

**Real run**

The request was "Can you check the test changes of (link to #67) against our rules? Review it as if it were not merged yet." The skill returned no blocking finding and two small ones. This is an extract:

> **0 blocking, 2 not blocking.** The most useful fix is in the new format reader, which could silently drop a contract value and leave both format tests green. A person decides whether to approve.
>
> **2\. [Does not block] Three headers do not fully cover the new tests**
> - **Where:** `frontend/src/pages/catalogue.dom.test.ts:8-10` (and two more)
> - **Rule:** F7
> - **Why it matters:** The catalogue risk list does not mention an error status from the API being shown as records or as nothing.
> - **Fix:** Add one clause to each of those parts.
>
> **Not checked:** I ran no tests. [...] The new and extended Playwright tests are `@regression`, which runs nightly, so those checks do not show them passing.

**Proposals**

| ID | Proposal | Right or wrong | Decision | Reason |
|---|---|---|---|---|
| `review-test-pr-1` | #58: in `navigation.spec.ts`, check that "Chet Baker Sings" is the first title of page 2, not only that it is visible | Right. The comment says "first", it is the 21st record of the seed, and a page that starts a few records early would pass | `pending` | |
| `review-test-pr-2` | #67: add the new risks to the headers of `catalogue.dom.test.ts`, `filters.dom.test.ts` and `e2e/tests/filters.spec.ts` | Right, but small. None of the three mentions what its new tests protect or depend on | `pending` | |
| `review-test-pr-3` | #67: make `contractFormats()` read every value of the list, because it stops at the first one that is not a plain word | Right, but it adds little. With `BOX-SET` added it returned only the other three. The values are names of a Java enum, which cannot have a hyphen | `pending` | |

### `triage-failure`

Not written yet.

### `fix-broken-test`

Not written yet.
