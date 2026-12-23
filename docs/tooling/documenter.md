# documenter (agent)

> Overview only. The full definition is private.

**Purpose.** Optional helper for tasks whose documentation work (guides, API, architecture, configuration) is larger than the implementing worker should take on.

**What it does**
- Runs after implementation and before review.
- Starts with `using-agent-skills` loaded and invokes `documentation-and-adrs` before its first edit (enforced by the same hook as the worker); for a need the orchestrator's skill gap check did not cover, searches with `find-skills` and lists the candidates in the task card for the owner to approve.
- Documents the behaviour that actually exists, verified against the code and the test evidence.
- Leaves its notes in the task card for the reviewer.

**Guarantees**
- Never invents features, APIs or configuration.
- Never changes application code or task status.
- Never commits; its edits land with the task after review.
- Never installs a skill without the owner's approval.
