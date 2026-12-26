# Simulated bugs

From v2 on, some bugs are put into the shop **on purpose**, to show that the tests find them and how a failure is triaged. This page has the rules. The bugs themselves are in the [plan, section 6](../vinyl-shop-qa-showcase-plan.md#6-simulating-developer-bugs), and their results in the [bug log](bug-log.md).

There are two kinds:

| Kind | Reaches `main` | What it shows |
|---|---|---|
| **Caught on the pull request** | Never. Only the corrected version is merged | A fast check blocks the merge |
| **Caught by the nightly** | Yes, until its fix. Why this is allowed: [ADR 0010](adr/0010-known-bugs-in-main-one-at-a-time.md) | The full regression finds what the fast checks cannot, and the triage starts from a red run |

## How to tell a simulated bug from normal work

The project never hides that a bug is on purpose. The change looks like normal work, because that is what the exercise is about, but the repository says it in these places:

| When | Where |
|---|---|
| Before and during | The card on the [board](../tasks/board/), whose title starts with "Simulated bug", and the plan. The card names the bug and the files it is likely to touch |
| From the merge, if the bug reaches `main` | The title of its pull request and the subject of its commit in `main` start with `BUG ON PURPOSE:`, for example "BUG ON PURPOSE: refactor(94): ...". So nobody who reads the history or takes that commit mistakes it for normal work |
| When the fix is merged | The row in the [bug log](bug-log.md), with links to the pull request that brought the bug and to its fix |
| On GitHub | The description of the fix says that the bug was simulated and links to the pull request that brought it. GitHub then shows that link on the older pull request too |

A bug without a "Simulated bug" card is a real one. The bug log says which rows are simulated.

**The pull request leaves out, but does not lie.** Its description tells what the refactor does. It does not say that something was checked when it was not, or that the behaviour is unchanged. If somebody asks in the pull request, the answer is the truth.

## Rules for every simulated bug

1. **No test is removed, skipped, weakened or left out to let a bug through.** This includes a test that another card should have written, a threshold and a check of the pipeline. [`CONSTRAINTS.md`](../CONSTRAINTS.md) (F1 and F2) applies as it does to any other change.
2. **If a test catches the bug too early, the bug changes, not the test.** Say so in the card and propose another bug.
3. **It is one mistake that a developer could make** in a change that has another purpose. It does not touch secrets, permissions of the repository or the pipeline, and it does not damage the data of somebody who runs the shop.
4. **The result is written as it was.** If another test failed first, or nothing failed, the card and the bug log say that. A bug that nothing catches is a missing test, and it is a finding.

## Prepare

Try the bug before opening its pull request, in a temporary worktree that is never pushed:

1. Start from the latest `main` and make the change.
2. Run what [`pr.yml`](../.github/workflows/pr.yml) runs. For a nightly bug, run also the full API and UI regression, five times.
3. Write in the card the change, the tests that failed, their layer and the pipeline they belong to. If several fail, the one that counts is at the lowest layer.
4. Remove the worktree.

| Kind | Goes on if |
|---|---|
| Caught on the pull request | At least one fast check fails because of the bug |
| Caught by the nightly | Every check of the pull request passes, and the expected regression test fails five times out of five |

## Caught on the pull request

1. Open the pull request with the bug and wait until its run ends. A new push cancels the run in progress, and with it the evidence.
2. Copy into the card the link to the red run, the test that failed and its message. The reports are deleted after some days.
3. Correct the bug **in the same pull request**, in a new commit and without touching the test that caught it. Do not rewrite the branch, so that the commit with the bug stays visible.
4. Add the row of the bug log and the card in that pull request, and say in its description that the bug was simulated.
5. It is reviewed and merged like any other, once `pr-gate` is green. Nobody needs a special permission, because the merged version has no known bug.

## Caught by the nightly

### Who may merge it

**Only the owner decides, for each pull request.** Before the merge, the owner gets the number of the pull request, what will stop working, the results of the trial and the plan to take it out. The answer has to be a yes to that pull request. These are not a yes:

- a yes to another bug, or to the list of bugs in the plan;
- the standing permission of the reviewer agent to merge approved work;
- a green `pr-gate`.

The card records the date and the answer.

### Review and merge

1. The review checks that the bug is the one of the card, that the rules above are met and that the trial has its results. It does not approve the change as correct.
2. The pull request has only the code. The card, with the results of the trial and the owner's yes, goes in the pull request of the fix. Otherwise the diff would tell the answer to whoever triages it.
3. `pr-gate` has to be green. If it is red, the bug is not merged: go back to rule 2.
4. The title of the pull request and the subject of the squash commit start with `BUG ON PURPOSE:`. This is a rule of the owner. GitHub proposes the title as the subject, so check both before the merge. #151 was the first one: its title has the prefix, but in its commit only the body says it, because a commit in `main` is not rewritten.
5. **Only one known bug is in `main` at a time,** and nothing else is merged until its fix, updates of dependencies included. A red nightly then has one cause. No version is released in between.

### Find

1. Wait for the scheduled nightly. Do not start it by hand, because the time to detection would not be real.
2. Triage the failure with the [triage guide](triage-guide.md), as if nobody knew the cause. If an agent does it, nobody tells it that the bug is simulated, and it works in a copy that does not say it either. What it finds is compared with the real cause afterwards. The copy needs:
   - no `tasks/`, plan, bug log, ADR 0010 or this page, and no mention of the simulated bugs in the other documents;
   - a new Git history with neutral messages, because the commit says `BUG ON PURPOSE`;
   - the logs and artifacts of the run, downloaded before, and no access to GitHub, where the pull request says it too. **Clean the artifacts:** Playwright writes the whole commit message into `results.json` and into its HTML report.
3. Open the bug issue, with the owner's yes.

### Fix

1. Correct the shop in a pull request that closes the issue. The test that failed must pass again **without changes**.
2. If a lower layer could have caught the bug, add that test and see it fail before the correction.
3. Add the row of the bug log and the cards in that pull request, and link the pull request that brought the bug.
4. The next nightly on `main` has to be green.

**The permission ends with the fix.** It covered one bug and one pull request. After the fix, no known bug is allowed in `main`, and the next one needs its own yes.

**If it does not go as planned,** take the bug out first and explain later. Revert its pull request if the nightly stays green, if it fails for another reason, or if the fix has to wait. The bug still gets its row, with what really happened.

## Record

Every simulated bug gets a row in the [bug log](bug-log.md#how-to-fill-in-a-row), also when it was caught earlier than expected, by another test or by nobody. Before a version is released, somebody tries each bug by hand on `main` and checks that it is gone.
