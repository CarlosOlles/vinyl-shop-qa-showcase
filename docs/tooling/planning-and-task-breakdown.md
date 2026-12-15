# planning-and-task-breakdown (skill)

> Overview only. The full definition is private.

**Purpose.** Turn a written plan into work an agent can finish reliably: small tasks with explicit acceptance criteria, ordered by their dependencies, with human checkpoints in between.

**What it does**
- Reads the plan and maps what depends on what before any code is written.
- Slices work vertically (one working feature path at a time) instead of layer by layer.
- Writes every task with the same fields: description, acceptance criteria, verification, dependencies, parent/children, files likely touched and size. Tasks that are too large are split.
- Bootstraps the backlog as a **folder-based Kanban board**: one folder per lane, one Markdown file per card, five lanes that always exist. The board can be viewed with [Tasks.md](https://github.com/BaldissaraMatheus/Tasks.md).
- Writes a plan index with decisions, risks and open questions for the owner.

**Guarantees**
- Never overwrites an unfinished backlog without asking.
- Every task has a way to prove it is done.
- Cards only move forward one lane at a time; nothing reaches `Done` without an independent review.
- A split task keeps its identity as a parent and is closed only by an aggregate review.

**Output in this repo:** [`tasks/`](../../tasks/).
