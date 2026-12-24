# Backlog

The backlog is a [Tasks.md](https://github.com/BaldissaraMatheus/Tasks.md) Kanban board. Each card is a Markdown file; each lane is a folder in [`board/`](board/). The ordered index and the reasoning behind it are in [`plan.md`](plan.md).

## Lanes and workflow

`TODO` → `In Progress` → `To Review` → `In Review` → `Done`

- Every task starts in `TODO`.
- The implementer moves it to `In Progress` when work starts and to `To Review` only after implementation and validation are finished.
- The reviewer moves it to `In Review` before inspecting it. `APPROVED` moves it to `Done`; `CHANGES_REQUESTED` adds the review report at the top of the card and sends it back to `TODO` (the only backward move).
- Statuses are never skipped, and nothing reaches `Done` without an independent review.
- Checkpoint cards (`C1`…`C10`) are **verification gates**. They go through the same lanes as any task: a worker runs every check on the card and records the evidence, then stops with a `NEEDS-OWNER` question asking for sign-off. The owner answers (approve, or what must be fixed first), and only then does the reviewer land the card. The first tasks after each checkpoint list it as a dependency, so nothing past a gate starts until the owner has signed it off.

## Priorities

Each task card has `**Priority:**` under its title: `HIGHEST` > `HIGH` > `MEDIUM` > `LOW` > `LOWEST`. Priority only orders tasks that are already eligible (dependencies done, no file conflicts); it never overrides dependencies.

- `HIGHEST`: everything depends on it (Task 01).
- `HIGH`: on the critical path or unblocks several tasks (checkpoints included); also decisions that are expensive to change later (API conventions, quality bar).
- `MEDIUM`: regular work.
- `LOW`: closes a phase without blocking anything (reporting, final docs).
- Parent cards (a task that was split, such as 14) keep `PARENT` after the number in the filename, stay in `TODO` until all children are `Done`, and are closed by an aggregate review.

## Running the board

The board runs in Docker (Docker Desktop must be running). Port 8090 is used because 8080 belongs to the Spring Boot app. Run the command **from the repository root**: the volumes are mounted relative to the current folder.

PowerShell (Windows):

```powershell
docker run -d --name vinyl-shop-qa-tasks -e PUID=1000 -e PGID=1000 -e TITLE="Vinyl Shop QA backlog" -p 8090:8080 -v "${PWD}/tasks/board:/tasks/" -v "${PWD}/tasks/.tasksmd-config:/config/" --restart unless-stopped baldissaramatheus/tasks.md
```

Bash (Linux, macOS; in Git Bash prefix it with `MSYS_NO_PATHCONV=1` so the container paths are not rewritten):

```bash
docker run -d --name vinyl-shop-qa-tasks -e PUID=1000 -e PGID=1000 -e TITLE="Vinyl Shop QA backlog" -p 8090:8080 -v "$(pwd)/tasks/board:/tasks/" -v "$(pwd)/tasks/.tasksmd-config:/config/" --restart unless-stopped baldissaramatheus/tasks.md
```

Then open http://localhost:8090. Later: `docker start vinyl-shop-qa-tasks` / `docker stop vinyl-shop-qa-tasks`.

`tasks/.tasksmd-config/` holds the board's local settings and is not committed. `tasks/orchestration/` holds the orchestrator's private configuration and run state and is not committed either.
