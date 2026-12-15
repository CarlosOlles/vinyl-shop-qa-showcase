# Tooling overview

These pages describe the custom Claude Code tooling used to build this project: what each piece is for, what it guarantees and how the pieces fit together. They are **overviews, not the definitions themselves**. The full skill and agent definitions are private and maintained outside this repository.

Nothing in this folder is loaded by Claude Code: these are documentation files, not skills or agent definitions. The workflow they support is explained in [`../ai-assisted-development.md`](../ai-assisted-development.md).

| Piece | Kind | Role |
|---|---|---|
| [`planning-and-task-breakdown`](planning-and-task-breakdown.md) | Skill | Turns a plan into a folder-based Kanban board of small, verifiable tasks. |
| [`backlog-orchestrator`](backlog-orchestrator.md) | Skill | Runs the board with several agents in bounded, resumable sessions. |
| [`backlog-worker`](backlog-worker.md) | Agent | Implements, tests and documents one task. |
| [`reviewer`](reviewer.md) | Agent | Reviews a finished task independently and lands it as one commit. |
| [`documenter`](documenter.md) | Agent | Optional; handles documentation work too large for the worker. |
