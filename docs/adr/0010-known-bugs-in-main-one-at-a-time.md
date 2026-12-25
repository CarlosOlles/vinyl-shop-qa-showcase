# ADR 0010: Known bugs may be in main, one at a time and with the owner's yes

- **Status:** Accepted
- **Date:** 2026-12-25
- **Related:** plan section 6, [ADR 0002](0002-fast-pr-suite-and-full-nightly-regression.md), [rules for the simulated bugs](../simulated-bugs.md), Tasks 88, 92 to 95, C10

## Context

The project simulates developers who introduce bugs, to show which layer finds them. Some are found on their pull request and never reach `main`. Others are meant for the nightly, which tests `main`: to be found there, they have to be merged.

The repository is public and `main` is the version that people clone. Merging a bug that is already known goes against the usual rule, so it needs a decision and limits. The owner agreed to it on 2026-12-25 (question 10 of Phase 4, in [`tasks/plan.md`](../../tasks/plan.md#questions-of-phase-4)).

## Decision

A simulated bug that only the full regression can catch may be merged into `main`, under these conditions:

1. The owner says yes to that pull request. No earlier or general permission counts.
2. Only one is in `main` at a time, and nothing else is merged until its fix.
3. No test, threshold or check is removed or weakened to let it through.
4. The repository says that it is on purpose: before the merge in its card, and after the fix in the bug log.
5. The permission ends with the fix.

How each step is done is in [the rules](../simulated-bugs.md).

## Alternatives considered

- **A branch for the bugs, with the nightly started by hand on it.** `main` would stay clean, but the scheduled run, the public report and its history cover only `main`. The time to detection would be invented, and the search for the change that caused the failure would have one commit.
- **A copy of the repository.** The same problems, plus a second set of secrets and reports to maintain.
- **A switch in the shop that turns a bug on.** Code that exists only to be wrong, in every version. The triage would find the switch and not a mistake that a developer makes.
- **Only bugs that the pull request catches.** The safest option, but it leaves out what the nightly is worth and the triage of a red run.

## Consequences

- The bug log has real runs, real times and real pull requests.
- For about a day or more, somebody who clones `main` gets a shop with a known bug. The board says so, no version is released in that time, and the shop is not deployed anywhere (D12).
- Other work waits while a bug is in `main`.
- The automatic checks cannot enforce this: `pr-gate` is green by design, and the reviewer agent could merge. The conditions depend on people and agents who follow the rules.
