# backlog-orchestrator (skill)

> Overview only. The full definition is private.

**Purpose.** Work through a backlog with several agents in parallel, without losing track of state and without lowering the review bar, for backlogs of any size.

**What it does**
- Coordinates: decides which tasks are ready, assigns them to [`backlog-worker`](backlog-worker.md) agents, sends finished ones to an independent [`reviewer`](reviewer.md), and checks that each approved task lands as exactly one clean commit (or one squash-merged pull request).
- Never implements anything itself.
- Keeps all run state on disk, so any session can stop and a fresh one can resume exactly where it left off. On resume it reconciles its records with the real repository: work done by the owner in the meantime is adopted, not overwritten.
- Runs in bounded sessions that stop cleanly before their context gets too large; for big backlogs, a bundled driver chains sessions until the work is done or needs the owner.
- Checks once per run whether the backlog uses technologies that no installed skill covers, searches for candidates and proposes them to the owner; it never installs one by itself.
- Collects decisions only the owner can make and presents them together, instead of guessing.

**Guarantees**
- Dependencies always come before priority.
- Two agents never edit the same file at the same time.
- An agent's own work is never approved by itself.
- Nothing outside a task's files ends up in its commit; other people's changes are never touched.
- Branch protection and failing checks are never bypassed, and nothing is force-pushed.

**In this repo:** see [`ai-assisted-development.md`](../ai-assisted-development.md#3-the-orchestrator) for how it is used here.
