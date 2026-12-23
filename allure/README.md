# Test report

Builds the public report of the full regression: every test of every layer in one [Allure](https://allurereport.org/docs/v3/) report, with its history, next to the [test pyramid page](../docs/test-strategy.md#test-pyramid-report). The nightly builds it in the job `test-report` and publishes it on GitHub Pages in `publish-report`.

## Where the results come from

| Layer | Adapter | Folder |
|---|---|---|
| Unit, integration and contract tests in Java | `allure-junit-platform` | `app/build/allure-results/<task>` |
| API E2E | `allure-junit-platform` | `api-tests/build/allure-results/<task>` |
| Frontend unit and Pact consumer tests | `allure-vitest` | `frontend/allure-results` |
| UI E2E | `allure-playwright` | `e2e/allure-results` |

The Java tests write them in every run, with no option to remember; it takes no noticeable time. In the frontend and in Playwright the reporter is added on the command line, so the pull request pipeline does not run it, except in the Pact consumer tests, which Gradle starts. PIT runs without the adapter.

## Locally

The Java suites need nothing special. The other two need their reporter on the command line:

```sh
npm --prefix frontend test -- --reporter=default --reporter=allure-vitest/reporter
npm --prefix e2e test -- --reporter=list,html,allure-playwright
```

Then:

```sh
npm --prefix allure ci --ignore-scripts
npm --prefix allure run build    # writes build/test-report/
npx --prefix allure allure open build/test-report/allure
npm --prefix allure test         # tests of the scripts of this folder
```

Delete `frontend/allure-results` and `e2e/allure-results` before running those suites again. Their reporters add files and never remove any, and Allure would show the old results as retries. A layer that has not run is missing from the report, and the script says which.

## Entry page

`index.html` shows both reports with a screenshot of their first screen. `screenshots.mjs` takes them from the report that has just been built, in the light and the dark theme, so they always belong to the run named on the page. They are part of the output and never committed.

It uses the Playwright and the Chromium of the UI tests. To have the screenshots in a local build, install them once:

```sh
npm --prefix e2e ci
cd e2e && npx playwright install chromium
```

Without them, or when a screenshot fails, the script prints a warning and the page keeps the text links. A missing image never stops the report.

## Categories

`allurerc.mjs` sorts the failures into three groups. They are a first guess: the [triage guide](../docs/triage-guide.md) decides.

| Category | What is in it |
|---|---|
| Infrastructure problems | The test never reached the shop: connection refused, no Docker, no browser |
| Test failures | The test stopped with an error that is not an assertion, or ran out of time |
| Product failures | An assertion did not hold |

A slow or broken shop can also make a test run out of time, so a "test failure" can still be a bug of the shop.

## History

Allure keeps the history in one file with a line per run, `history.jsonl`, limited to 30 runs. Each nightly downloads the file of the run before, adds itself and uploads it again as the artifact `allure-history`.

An artifact expires, after 90 days at most. Every nightly uploads a new one, so the history is only at risk when no nightly runs for that long. GitHub can cause that: it disables the schedule of a repository after 60 days without activity. Two things cover it:

- The published site has a copy of the file and does not expire. The nightly uses it when there is no artifact. While Pages is off, this copy does not exist.
- When neither has the file, the run shows the warning "No test history" and starts a new one.

Not chosen: the Actions cache, which GitHub empties after 7 days without use, and a branch for the history, which needs a token that can write to the repository in the job that runs Allure and its dependencies.

A run on another branch continues its own history, or else the one of `main`, and never changes the one of `main`.

## What is kept out

Anyone can read the page, so `build-report.mjs` gives Allure a copy of the results without:

- the name of the machine, and the paths of the repository and the home folder;
- every attachment that is not an image or a video. Playwright traces hold all the requests of a test. They stay in the artifact `reports-e2e`;
- any file that is not a test result, such as `environment.properties`;
- the steps of the frontend tests. The adapter records each attempt of `vi.waitFor` as a step, so tests that passed would show failed steps.

Allure 3 also adds Google Analytics to every report, without an option to turn it off. The script removes it, and fails if a new version of Allure adds it in a different way.
