# backlog-worker (agent)

> Overview only. The full definition is private.

**Purpose.** Implement one assigned task end to end: production code, automated tests and the documentation of its own change.

**What it does**
- Works only on the task it is given and only on the files it owns for that task.
- Starts with `using-agent-skills` loaded as a map of the skills, then, before its first edit, invokes the skills the task needs (test-first development and thin slices for any behaviour change, official-docs checks for library APIs, API design, UI, CI…). A hook enforces this: file edits are refused until the agent has invoked at least one skill.
- Follows the invoked skills' workflows, e.g. writes the failing test before the production code.
- Records in the task card only the skills it actually invoked, each with evidence, plus those it considered and skipped.
- Uses the closest installed skill; for a need the orchestrator's skill gap check did not cover, searches with `find-skills` and lists the candidates in the task card for the owner to approve.
- Addresses every finding when a task comes back from review.
- Raises decisions it should not take (architecture, cross-task contracts, owner choices) instead of guessing.
- Leaves a complete handoff in the task card and moves it to review.

**Guarantees**
- Runs the project's tests before handing off and never reports tests it did not run.
- Never edits files owned by other agents or the owner.
- Never approves or merges its own work.
- Never installs a skill without the owner's approval.
