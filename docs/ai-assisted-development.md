# AI-assisted development workflow

This project is built with [Claude Code](https://claude.com/claude-code). This document explains the approach: which skills are used and why, how the backlog is kept as a Kanban board made of folders, and how an orchestrator coordinates several agents while keeping the same review bar a human team would have.

> Scope: this is about *building* the project. AI applied to the QA work itself (the six QA skills versioned in `.claude/skills/`: test design, exploration, writing, review, triage and fixing) is described in [AI in QA](ai-in-qa.md). How the agents use those skills in a task is in [section 1](#the-qa-skills-in-a-task).

## At a glance

```mermaid
flowchart LR
    P[Project plan<br/>written by the owner] --> S[Planning skill]
    S --> B[(Board<br/>tasks/board/)]
    B --> O[Orchestrator]
    O --> W[Worker agent<br/>implements + tests + docs]
    W --> R[Reviewer agent<br/>independent review]
    R -->|approved: one squash-merged PR per task| G[(main)]
    R -->|changes requested| B
    O -.->|decisions,<br/>checkpoints| H((Owner))
```

The owner (a human) writes the plan, takes every product and architecture decision, and signs off checkpoints. Agents plan the work, implement it, review each other's work and land it, and every step leaves a trace in the repository.

---

## 1. Skills

A **skill** is a packaged set of instructions that Claude Code loads when a piece of work matches it: a process, a checklist and the mistakes to avoid. Skills make the agent's behaviour repeatable: the same kind of task is done the same way every time, and the rules can be improved like any other file.

The general skills and the agent definitions are maintained privately, outside this repository. Only the six QA skills are part of it; overviews of the custom pieces are in [`tooling/`](tooling/). Each agent chooses the skills a task needs and records them in the task card, so every card shows which skills were used for it. To make that choice the same in every task, every agent (worker, documenter and reviewer) starts with `using-agent-skills` loaded: the meta-skill that decides which other skills apply. Skills that are not installed yet are looked for once per run, by the orchestrator (see "Skill gap check" below). An agent searches with `find-skills` itself only when its task turns up a need that check did not cover; it never installs a skill on its own: it lists the candidates in the task card for the owner to approve and carries on with the closest installed skill. The reviewer also always starts with `code-review-and-quality` loaded: every review needs that checklist, so it is not left to a choice made per task. It can still add other skills (security, testing) when a task calls for them.

**Loaded is not used.** An audit on 2026-12-17 of the agent transcripts showed that preloading the meta-skill was not enough: 66 of the 68 agents run so far had never invoked a skill, yet their task cards listed skills as "used". Three changes close that gap:

- **The dispatch names the skills.** The orchestrator adds a `Skills:` line to each worker's assignment, picked from the card (behaviour change: `test-driven-development` and `incremental-implementation`; library APIs: `source-driven-development`; and so on), and checks the worker's report covers it before asking for review.
- **A hook enforces the gate.** The worker and documenter definitions carry a `PreToolUse` hook that refuses file edits until the agent has invoked at least one skill with the `Skill` tool (`find-skills` does not count, because it only searches for skills to install), and tells it which skills fit which work. It cannot see edits made through the shell, so the next two points still matter.
- **The record must be honest and is checked.** "Skills used" lists only skills actually invoked, each with evidence (for example the test that was written and seen failing first). The reviewer treats a missing or unsupported record as a finding.

**Skill gap check.** Up to 2026-12-23 no agent had ever used `find-skills`: a general skill such as `test-driven-development` always fits well enough, so nobody asked whether a dedicated one existed. The orchestrator now asks once per run. It compares the technologies of the pending tasks with the installed skills, searches online for the ones no skill covers, and records the result in its ledger. Candidates are proposed to the owner in the session report; they never hold up a task, and nothing is installed without the owner's approval.

| Stage | Skill | Why it is used here |
|---|---|---|
| Every stage | `using-agent-skills` | Picks the skills that apply to each piece of work. Always loaded into the worker, documenter and reviewer agents at startup. |
| Orchestration | `find-skills` | Searches online, once per run, for skills covering technologies that no installed skill covers; candidates are only proposed, and the owner decides what gets installed. |
| Planning | `planning-and-task-breakdown` | Turns the project plan into small, ordered tasks with acceptance criteria and verification, and creates the board. |
| Planning | `constraint-driven-development` | Writes the quality bar (`CONSTRAINTS.md`) as a contract and watches for anything that lowers it: skipped tests, weakened assertions, lowered thresholds. For a QA portfolio this is the most important guard-rail. |
| Planning | `context-engineering` | Keeps `CLAUDE.md` short and useful, so every session and every agent starts with the project's rules. |
| Implementation | `incremental-implementation` | Builds each task in thin slices that are checked one by one, so the system stays in a working state. |
| Implementation | `test-driven-development` | Business rules (cart total, discounts, rounding, accent-insensitive search) are written test-first. |
| Implementation | `api-and-interface-design` | The REST API's shared rules (errors, pagination, money) are settled before any endpoint, because Pact contracts and the OpenAPI baseline freeze them. |
| Implementation | `source-driven-development` | Library usage (Spring Boot, Testcontainers, Pact, Playwright, PIT) is checked against official documentation instead of memory, because these APIs change between versions. |
| Implementation | `frontend-ui-engineering`, `fixing-accessibility` | Framework-free TypeScript frontend with semantic, accessible markup, which also gives Playwright robust role-based selectors. |
| Implementation | `frontend-design` | The visual direction, layout and typography of a page people see first, such as the entry page of the test reports. The two skills above then make it responsive and accessible. |
| Implementation | `security-and-hardening` | JWT, roles and secrets handling (v3 and v4). |
| Implementation | `debugging-and-error-recovery` | Root-cause analysis when something fails, instead of retrying or guessing. |
| Delivery | `ci-cd-and-automation` | The PR and nightly workflows, Allure and Slack. |
| Delivery | `git-workflow-and-versioning` | Branches, conventional commits, releases and changelog. |
| Delivery | `shipping-and-launch` | The final publication. |
| Documentation | `documentation-and-adrs` | Test strategy, ADRs and the triage guide. |
| Review | `code-review-and-quality` | The reviewer's checklist: correctness, tests, architecture, security, documentation. Always loaded into the reviewer agent at startup. |
| QA skills | `skill-creator` | Creates the project's own QA skills in `.claude/skills/`, and evaluates them again when they change. |
| Testing work | The six QA skills | See the next section. |
| Orchestration | `backlog-orchestrator` | Runs the board with several agents (section 3). |

### The QA skills in a task

Agents use the project's QA skills for the testing part of a task, next to the general skills above. This is the rule since Task 66. Until then the skills had run only to be evaluated and reviewed.

| Agent | When | Skill |
|---|---|---|
| Worker | A story or a new behaviour needs test cases | `story-to-test-cases` |
| Worker | A feature runs locally and its limits are not known. It needs the Playwright MCP, which only the owner approves | `explore-feature` |
| Worker | A case of the task is ready to be written as a test | `write-tests` |
| Worker | A pipeline or a test fails and the cause is not clear | `triage-failure` |
| Worker | The failure is in the test | `fix-broken-test` |
| Reviewer | The pull request changes tests or their configuration | `review-test-pr` |

- **The result is a proposal to the agent too.** The agent checks it against the code before using it. A case that the card does not ask for, a doubt about a requirement and a bug of the shop go into the card for the owner. They are not solved on the way.
- **The verdict stays with the reviewer.** `review-test-pr` is one input. The reviewer still runs the tests and reads the whole change, and it is the reviewer who merges. The skill itself cannot.
- **A refusal is an answer.** If `fix-broken-test` changes nothing because the shop is wrong, the agent does not change the test in another way. Nothing enforces this, so the reviewer looks for it.
- **The skill does not see the conversation.** The agent passes everything in the arguments, with the path of its worktree, because its session may have started in another folder.
- **The agent calls the skill with the `Skill` tool.** If it only reads `SKILL.md`, the denied commands of the skill do not apply.
- **The card says which QA skills were used**, like any other skill, and what was done with their results.

---

## 2. The backlog: a Kanban board made of folders

The backlog is not in Jira or GitHub Projects. It is a folder in the repository, compatible with [Tasks.md](https://github.com/BaldissaraMatheus/Tasks.md):

```
tasks/
├── plan.md            # ordered index, decisions, risks, open questions
├── README.md          # workflow rules and how to run the board UI
└── board/
    ├── TODO/          # one Markdown file per card
    ├── In Progress/
    ├── To Review/
    ├── In Review/
    └── Done/
```

**A lane is a folder, a card is a file, and moving a card is moving the file.**

Every card has the same structure: description, acceptance criteria, verification, priority, dependencies, likely files and size. As work progresses, the card collects the implementer's handoff and the reviewer's report. When a task is done, its card is its full record: what was asked, what was built, how it was tested and who approved it.

### Rules

- Cards move forward **one lane at a time**. The only way back is a rejected review, which returns the card to `TODO` with the findings at the top.
- Nothing reaches `Done` without an **independent review**. The implementer never approves their own work.
- **Checkpoint cards** (`C1`…`C7`) are gates between groups of tasks. A worker runs the checks on the card (tests green, the app works end to end) and records the evidence, then stops for the owner's sign-off. The tasks after a checkpoint depend on it, so the orchestrator cannot start them before the owner signs.
- A task that turns out too large becomes a parent of smaller tasks and is closed only when all of them are done and reviewed together.

### Why folders instead of a SaaS tracker

- **Versioned with the code.** A card's move travels in the same change as the work it describes, so the history shows both.
- **Native to agents.** Agents read and update cards as plain files, with no integrations or tokens to manage.
- **Reviewable.** Changes to scope, acceptance criteria or review findings show up in diffs like any other file.
- **Free and offline**, and readable without any tool. Tasks.md serves the same folders as a visual Kanban board (see [`tasks/README.md`](../tasks/README.md)).

### Board vs GitHub Issues

They are kept apart on purpose:

- **GitHub Issues** hold the *product* work the project demonstrates: user stories with Gherkin acceptance criteria, bug reports from nightly triage and `flaky` issues.
- **The board** holds the *engineering* tasks that implement them.

A task card links to the issue it serves.

---

## 3. The orchestrator

The orchestrator coordinates several Claude Code agents working on the board at the same time. It never writes code itself: it decides what is ready, hands it out, keeps track of the run and checks the results.

### Roles

| Role | Responsibility |
|---|---|
| **Orchestrator** | Picks the tasks that are ready, decides which files each agent may touch, dispatches agents, tracks progress, checks every result before accepting it. |
| **Worker agent** | Implements one task: code, tests and documentation of its own change. Hands it off for review. |
| **Reviewer agent** | Independent of the worker. Runs the tests itself, reviews code and docs, and either approves (the task lands as one commit) or sends it back with findings. |
| **Documenter agent** | Optional, for documentation work too large for the worker. |
| **Owner** | Answers the questions agents should not answer, signs off checkpoints, approves anything outward-facing. |

### Principles

- **Separation of duties.** The one who builds a change never approves it, exactly as in a human team with mandatory code review.
- **Parallel work without collisions.** Several workers run at once, but each one owns a defined set of files and no two agents edit the same file at the same time. The only exception was `docs/ai-in-qa.md` while the six QA skills were written: each worker edited its own copy, in its own worktree, and only the section of its skill.
- **Dependencies first.** A task starts only when everything it depends on has landed. Priority only decides between tasks that are already ready.
- **Resumable by design.** The state of a run lives in the repository, not in an agent's memory. Any session can stop, and the next one picks up exactly where it left off, adopting anything the owner changed in between.
- **Bounded sessions.** Long backlogs are processed in short sessions that end cleanly, so quality does not degrade as work piles up.
- **Lean communication.** Details go into the task card; agents report back in a few lines. This keeps coordination cheap and the record complete.
- **Escalate, don't guess.** When a decision belongs to the owner, the agent writes the question with its options and a recommendation, and the work that depends on it waits. Questions are collected and answered together.
- **Same gates as humans.** Once the repository is on GitHub, every task lands as its own pull request and must pass the same required checks (`pr.yml`) as any human change. Protections are never bypassed.

### Per-task flow

```mermaid
sequenceDiagram
    participant O as Orchestrator
    participant W as Worker
    participant R as Reviewer
    participant B as Board
    O->>W: assign task + owned files
    W->>B: TODO → In Progress
    W->>W: invoke skills (gate), then test first, implement, document
    W->>B: handoff in card → To Review
    O->>R: request independent review
    R->>B: → In Review
    R->>R: run tests, review code + docs
    alt approved
        R->>B: → Done (in the PR), squash-merge once pr-gate is green
        O->>O: verify the squash commit contains only that task
    else changes requested
        R->>B: findings at top of card → TODO
        O->>W: rework (escalated if it keeps failing)
    end
```

---

## 4. Where the human stays in the loop

- The **plan** and decisions D1–D12 are the owner's; agents propose and the owner decides.
- **Checkpoint cards** stop the flow until the owner signs off the evidence collected for them.
- **Owner questions** are never answered by an agent.
- **Outward-facing actions** need explicit confirmation: the first push, repository settings, creating issues, secrets, Slack. The repository is public, so everything pushed is published.
- The **quality bar** in `CONSTRAINTS.md` can only be changed by the owner.

## 5. Simulated bugs have their own rules

Part of this project simulates a developer who introduces bugs that the test suites must catch: some are blocked by the PR pipeline, others only by the nightly regression (see the plan, section 6). Each one has its card on the board, and a worker can prepare it like any other task. What changes is the review and the merge, because a reviewer would normally reject a known bug:

- A bug that the pull request catches is never merged. Only its corrected version is, with the usual review.
- A bug meant for the nightly is merged only after the owner says yes to that pull request. The standing permission of the reviewer agent to merge approved work does not count.

The [rules for the simulated bugs](simulated-bugs.md) say how each step is done, and the [bug log](bug-log.md) says which changes were on purpose.

## 6. Keeping this document current

This document describes the workflow as it is used. When a skill is added or dropped, or the board rules change, this file is updated in the same change.
