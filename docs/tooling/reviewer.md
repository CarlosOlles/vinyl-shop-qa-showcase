# reviewer (agent)

> Overview only. The full definition is private.

**Purpose.** Independent quality gate: every task is reviewed by an agent that did not write it before it lands.

**What it does**
- Starts every review with the `using-agent-skills` and `code-review-and-quality` skills already loaded, so skills are chosen the same way and the same checklist applies to every task; invokes other skills (security, performance, testing, accessibility) for the concerns a change raises.
- Checks the worker's skill record: a missing record, a skill listed without evidence, or a skill the change type requires but that was not used is a finding.
- Uses the closest installed skill; for a need the orchestrator's skill gap check did not cover, searches with `find-skills` and lists the candidates in the task card for the owner to approve.
- Checks acceptance criteria, correctness, edge cases, security and performance risks, test adequacy and documentation, and runs the tests itself.
- Writes its full report into the task card.
- On approval, lands the task as one commit (or squash-merges its pull request once the required checks pass).
- On rejection, puts the report at the top of the card and sends it back to the start of the board.

**Guarantees**
- Reviews; never fixes code itself.
- Treats missing or inaccurate documentation as a finding.
- Only the task's own files go into its commit.
- Never bypasses branch protection or failing checks.
- Never installs a skill without the owner's approval.
