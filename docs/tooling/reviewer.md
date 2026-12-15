# reviewer (agent)

> Overview only. The full definition is private.

**Purpose.** Independent quality gate: every task is reviewed by an agent that did not write it before it lands.

**What it does**
- Starts every review with the `code-review-and-quality` skill already loaded, so the same checklist applies to every task; adds other skills (security, testing) when a task needs them.
- Checks acceptance criteria, correctness, edge cases, security and performance risks, test adequacy and documentation, and runs the tests itself.
- Writes its full report into the task card.
- On approval, lands the task as one commit (or squash-merges its pull request once the required checks pass).
- On rejection, puts the report at the top of the card and sends it back to the start of the board.

**Guarantees**
- Reviews; never fixes code itself.
- Treats missing or inaccurate documentation as a finding.
- Only the task's own files go into its commit.
- Never bypasses branch protection or failing checks.
