# Triage guide

What to do when a test fails: find out what kind of failure it is, then record it so that somebody else can fix it. The examples are possible cases, not failures that have happened.

Two rules apply to every failure:

- **Classify first, fix second.** Changing a test to make it pass before knowing why it failed can hide a real bug.
- **A test that caught a real bug is never skipped or weakened.** It stays red until the fix lands ([`CONSTRAINTS.md`](../CONSTRAINTS.md), F1 and F2).

## Categories

| Category | What is wrong | Example | What to fix |
|---|---|---|---|
| **Product** | The shop does not do what the acceptance criteria or the API contract say | Searching for `camaron` no longer finds "Camarón" | The application |
| **Test** | The shop is right and the test is wrong or out of date | A button was renamed on purpose and the test looks for the old name | The test |
| **Data** | The shop and the test are right, but the data is not what the test needs | A new migration changes the price of a record whose total a test checks | The seed or the test's setup |
| **Infrastructure** | The test could not run properly because of something around it | The database image could not be downloaded, or the runner ran out of time | The pipeline or the environment, or nothing if the outage was external |
| **Flaky** | The same code passes and fails without any change | A test passes only when it runs before another one | The cause of the instability, in the test or in the shop |

## How to decide

Answer the questions in order and stop at the first one that gives a category.

1. **Did the test get as far as checking the shop?** If the build, a container, a download or the runner failed first, it is **infrastructure**. Many unrelated tests failing at once points the same way. But if the application itself did not start, read its log before deciding: a broken migration or setting is a **product** bug.
2. **Does it fail again on the same commit?** Run it again, locally if possible.
   - If it passes, it is **flaky**. Playwright does this by itself in CI: it retries once and reports a test that passes the second time as flaky. The other suites have no retries.
   - A pass is not the end of the triage. The instability has a cause, and it can be a real bug in the shop, such as two requests arriving in the wrong order.
3. **Is the data what the test expects?** Look for a changed seed, a missing record or something left behind by another run. If so, it is **data**. If the shop itself wrote the wrong data, it is **product**.
4. **What should the shop do?** Decide from the requirement, not from the code or the test. Find the test in the [traceability matrix](traceability.md) and read the scenario in its story. For the API, read the [conventions](api-conventions.md) and [`openapi.yaml`](openapi.yaml).
   - The shop does something else: **product**.
   - The shop does what the requirement says: **test**.
   - The requirement does not say: ask the product owner. Do not guess, and do not change the test meanwhile.

When a lower layer fails too, start there: it usually points closer to the cause.

## Where to look

The artifacts are at the bottom of the run's page on GitHub. Which ones there are depends on the pipeline and on the step that failed.

| Evidence | Where |
|---|---|
| Which layers failed in the nightly | The table on the run's summary page |
| Failed test and message | The log of the failed job and the test reports among the run's artifacts. Locally, the reports are in `app/build/reports/` and `api-tests/build/reports/` |
| Logs of the shop and the database | The container logs among the run's artifacts, or `docker compose logs` locally |
| UI failures | The Playwright report, which has the trace and the video of every failure. Locally, open it with `npx playwright show-report` in `e2e/` |
| Contract failures | The message names the field that differs. For OpenAPI, see [what each message means](test-strategy.md#openapi-baseline) |

To run one test again:

| Layer | Command |
|---|---|
| Backend | `./gradlew :app:test --tests '*RecordSearchTest'` |
| Frontend | `npm --prefix frontend test -- catalogue.dom.test.ts` |
| Contract | `./gradlew contractTest` |
| API | `./gradlew :api-tests:apiRegressionTest --tests '*CartApiTest'`, with the shop running |
| UI | `npx playwright test cart.spec.ts` in `e2e/`, with the shop running |

## Find the change that caused it

On a pull request, the cause is normally in that pull request. A nightly failure can come from any change merged since the last green run:

1. Take the commits of the last green nightly and of the failed one, and list what was merged between them: `git log --oneline <green>..<failed>`. Each pull request is one commit.
2. If the list does not make the cause clear, run the failing test on the commits in between with `git bisect`.
3. If the failure also happens on the green commit, no merge caused it. Go back to the questions above and suspect the data, the environment or a flaky test.

## What to do next

**Caught on a pull request.** Fix it in the same pull request. It needs no issue, unless the failure has nothing to do with the change.

**Caught by the nightly.**

1. Open an issue with the bug report form. An outage outside the project that is already over needs no issue: run the nightly again, and open one if it comes back.
2. Add the label of the category. The form only adds `bug`.

   | Category | Label |
   |---|---|
   | Product | `triage: product` |
   | Test | `triage: test` |
   | Data | `triage: data` |
   | Infrastructure | `triage: infrastructure` |
   | Flaky | `flaky`, plus the label of the cause once it is known |

3. Fix it in a pull request that closes the issue. For a product bug, the test that failed must pass again **without changes**. If a lower layer could have caught the bug, add that test too.

**In both cases,** if the bug was injected on purpose, add a row to the [bug log](bug-log.md) and follow the [rules for the simulated bugs](simulated-bugs.md).

**Only `mutation` or a coverage gate is red in the nightly.** Every test passed, so there is no failure to classify: new code came in without enough tests, or a test was removed or weakened. Find it in the report (`reports-mutation`, `reports-backend` or `reports-frontend`) and add the missing tests ([how to read the mutation report](test-strategy.md#mutation-testing)). Never lower the threshold.

## What goes into the bug issue

Someone who has not seen the failure must be able to reproduce it from the issue alone. These are the fields of the [bug report form](../.github/ISSUE_TEMPLATE/bug-report.yml):

| Field | What to write | Required |
|---|---|---|
| Triage category | The category from this guide | Yes |
| Where it was detected | PR pipeline, nightly regression or manual testing | Yes |
| Version / commit | The commit that was tested, not the latest one on `main` | Yes |
| Steps to reproduce | The command and the name of the test, or numbered steps | Yes |
| Expected result | What the requirement says, with a link to the story | Yes |
| Actual result | What happened, with the exact message or value | Yes |
| Test data | The records, cart or request that were used | If any |
| Logs | Only the lines that matter, without passwords or tokens | If any |
| Playwright trace / report | A link to the run or the report | For UI failures |
| Suspected root cause | Your best explanation and the pull request you suspect. Say that it is a guess if it is one | If known |
| Test and layer that caught it | The bug log needs it | If a test caught it |

Artifacts are deleted after some days (30 in the nightly), so copy the message and the important log lines into the issue instead of only linking to the run.
