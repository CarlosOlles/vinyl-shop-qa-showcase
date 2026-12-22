# Bug log

Which test caught each bug, at which layer, and how long it took. The log shows what each layer of the [test pyramid](test-strategy.md#pyramid) is worth in practice.

From v2 on, some pull requests introduce a bug on purpose, to put the test suites to work ([plan, section 6](../vinyl-shop-qa-showcase-plan.md#6-simulating-developer-bugs)). Each of those bugs gets a row here once it is caught, so it is always clear which changes were sabotage and which were normal work.

**There are no entries yet:** v1 has no injected bugs.

| Bug | PR that introduced it | Test and layer that caught it | Where (PR / nightly) | Time to detection |
|---|---|---|---|---|

## How to fill in a row

| Column | What to write |
|---|---|
| Bug | What went wrong for the user, in one sentence, with a link to the bug issue. A bug caught on its own pull request has no issue |
| PR that introduced it | Link to the pull request. The [triage guide](triage-guide.md#find-the-change-that-caused-it) explains how to find it after a nightly failure |
| Test and layer that caught it | Test class or file, test name and layer. If several tests failed, the one at the lowest layer. If triage found that the test was wrong or flaky and the shop was fine, say so here |
| Where (PR / nightly) | `PR` if the check blocked the merge, `Nightly` if the bug reached `main` |
| Time to detection | `PR`: from the push that contains the bug to the failed check. `Nightly`: from the merge to the failed run |

Add the row in the pull request that fixes the bug. Do not edit older rows, except to correct a mistake.
