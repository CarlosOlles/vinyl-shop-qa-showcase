# documenter (agent)

> Overview only. The full definition is private.

**Purpose.** Optional helper for tasks whose documentation work (guides, API, architecture, configuration) is larger than the implementing worker should take on.

**What it does**
- Runs after implementation and before review.
- Documents the behaviour that actually exists, verified against the code and the test evidence.
- Leaves its notes in the task card for the reviewer.

**Guarantees**
- Never invents features, APIs or configuration.
- Never changes application code or task status.
- Never commits; its edits land with the task after review.
