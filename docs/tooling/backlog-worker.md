# backlog-worker (agent)

> Overview only. The full definition is private.

**Purpose.** Implement one assigned task end to end: production code, automated tests and the documentation of its own change.

**What it does**
- Works only on the task it is given and only on the files it owns for that task.
- Chooses the relevant skills for the task on its own (testing, API design, security…) and records which ones it used.
- Addresses every finding when a task comes back from review.
- Raises decisions it should not take (architecture, cross-task contracts, owner choices) instead of guessing.
- Leaves a complete handoff in the task card and moves it to review.

**Guarantees**
- Runs the project's tests before handing off and never reports tests it did not run.
- Never edits files owned by other agents or the owner.
- Never approves or merges its own work.
