# Task 37: Slack notifications

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:human] [tag:S]

**Description:** Nightly result posted to a real Slack workspace through an Incoming Webhook stored as a GitHub secret (decision D5).

**Acceptance criteria:**
- [x] Owner creates the workspace/webhook and stores it as `SLACK_WEBHOOK_URL` (never committed).
- [x] Message: ✅/❌, branch and commit, per-layer run/passed/failed/flaky/skipped (from the summary data of Task 35), duration, links to the report and the run.
- [x] Notification step runs on success and failure; skipped cleanly if the secret is missing.

**Verification:**
- [x] A manual nightly run posts the message to Slack.

**Dependencies:** 35

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `.github/scripts/slack-message.*`

**Estimated scope:** Small

## Verification in Slack (2026-12-23)

The owner created the webhook and saved it as the repository secret `SLACK_WEBHOOK_URL`. Nightly [51289711063](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063) on `main` at `b07c0e3` was started by hand, and `notify-slack` logged "Posted to Slack."

The owner confirmed with a screenshot that the message arrived in the channel: ✅ "Nightly regression passed", branch, commit, duration (3 min 16 s) and the six layers, 626 cases, all passed. "Report" opens <https://carlosolles.github.io/vinyl-shop-qa-showcase/> and "Run" opens that nightly.

**Not verified in Slack:** a message for a failed night. It is covered by the unit tests of `slack-message.mjs`.

## Owner steps (done)

Only the owner does this. The webhook URL is a password for the channel: never paste it in an issue, a pull request, a file or a chat.

1. Create a free Slack workspace, or use an existing one, with a channel for the results, for example `#nightly`.
2. At https://api.slack.com/apps: "Create New App", "From scratch", choose a name and the workspace.
3. In the app: "Incoming Webhooks", switch it on, "Add New Webhook to Workspace", choose the channel, allow it, and copy the URL.
4. In a terminal in the repository: `gh secret set SLACK_WEBHOOK_URL`, and paste the URL when it asks. Do not add it to the command itself, where the shell history keeps it. Or on GitHub: Settings, "Secrets and variables", Actions, "New repository secret".
5. After the merge: `gh workflow run nightly.yml`. The message arrives after about three minutes. If not, the log of the `notify-slack` job gives the reason.

## Handoff, round 1

**Summary.** `nightly.yml` has a last job, `notify-slack`, that needs every other job and always runs. `slack-message.mjs` builds the message and posts it. The numbers come from `readLayers()` and `countResults()` of Task 35. `test-summary.mjs` did not change.

What the script sent to a local fake Slack, with the real artifacts of nightly [51204347919](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51204347919) (the branch, commit and links were test values, and the duration ran until the test):

```
*✅ Nightly regression passed*
Branch: main  |  Commit: a102bf9  |  Duration: 3 min 10 s
Layer            Run  Passed  Failed  Flaky  Skipped
Unit (frontend)  177     177       0      0        0
Unit (backend)   116     116       0      0        0
Integration      227     227       0      0        0
Contract          29      29       0      0        0
API E2E           39      39       0      0        0
UI E2E            15      15       0      0        0
Report  |  Run
```

**Files.** `.github/scripts/slack-message.mjs`, `.github/scripts/slack-message.test.mjs`, `.github/workflows/nightly.yml`, `docs/test-strategy.md`, `CLAUDE.md`, this card.

**Tests**

- `node --test .github/scripts/*.test.mjs`: 51 of 51, 15 of them new.
- `actionlint` 1.7.12: clean.
- Nightly on this branch, without the secret: [51204887064](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51204887064). Green; `notify-slack` logged that the secret is not set and passed.
- The run cancelled at 00:11Z, [51205520896](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51205520896), **was cancelled on purpose**, to test that case. `notify-slack` still ran, got `cancelled` for five of the six jobs, and passed.
- A run with a failed job was not made on GitHub. The unit tests cover its message, and `if: always()` is the same condition the cancelled run proved.
- Nothing was sent to Slack. How the message looks there is not verified: that is the open verification box.

**Decisions**

- ✅ only when every job succeeded. `mutation` and the coverage gates can fail with every test green, so the message names each job that did not succeed.
- A layer without a report says "no results" and one that lacks a suite says "incomplete", instead of numbers that look fine.
- When Slack rejects the message, `notify-slack` and the run go red, although the tests passed. A deleted webhook would otherwise go unnoticed. There is no retry: re-run the job. The duration then counts from the re-run.
- Runs on other branches (`--ref`) post too; the message shows the branch.
- Security: the secret is only in the step that posts, not in those of the actions. The script never prints the URL or a `fetch` error that may contain it, does not follow redirects, and escapes the branch name, so `<!channel>` in it notifies nobody.

**For Task 36.** Change `REPORT_URL` in the `notify-slack` job to the Allure page. Until then "Report" opens the artifacts of the run.

**Documentation.** A paragraph in `docs/test-strategy.md` and a sentence in `CLAUDE.md`. No ADR: D5 already holds the decision.

**Skills used**

- `test-driven-development`: the 15 tests seen failing against a stub before the script was written.
- `source-driven-development`: Slack's docs on webhooks, escaping and text objects, and GitHub's on secrets, contexts, status functions and the run API, read before writing.
- `ci-cd-and-automation`: the job, and the two runs above.
- `security-and-hardening`: the security decisions above, each with a test except the scope of the secret.

**Remaining.** The owner steps above.

**PR.** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/70

## Review, round 1: APPROVED

**Still open:** the owner creates the webhook and the `SLACK_WEBHOOK_URL` secret, then a manual nightly posts to Slack ("Owner steps"). The card stays in `In Review` until then.

Reviewed at `fd25f39`. No blocking findings.

**Checks**

- `node --test .github/scripts/*.test.mjs`: 51 of 51. `actionlint` 1.7.12 on `nightly.yml`: clean. `pr-gate` green on `fd25f39`.
- Eight mutations of `slack-message.mjs`, one at a time (redirect, cancelled or failed, error text, exit code, skipped jobs, `verbatim`, incomplete layer, `trim`): the tests caught each one.
- Runs read on GitHub, both on `94f13e3` (only the card changed after it): [51204887064](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51204887064) is green, and in [51205520896](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51205520896), cancelled, `notify-slack` ran and passed. Both ran without the secret.
- Not verified: a post to the real Slack, and a run on GitHub with a failed job. `if: always()` covers that case, and the unit tests cover its message.

**Questions of the dispatch**

- Webhook leak: none found. The secret is in the `env` of one step, which runs only `gh api` and our script. No error prints the URL (tested with a refused connection and an invalid URL), redirects are refused, and the job uploads no artifact. The nightly has no pull request trigger, so code from a fork never runs with the secret. Whoever can push a branch could read it, as with any repository secret.
- Failed and cancelled jobs: `needs` lists the six other jobs, with `always()` on the job and on the step that posts.
- Missing secret: a clean skip, also for a value of only spaces. Seen in both runs.
- Rejected post turns the nightly red: right. The failed job is `notify-slack`, so it is not mistaken for a test failure, and a deleted webhook would otherwise go unnoticed. The cost is a red night when Slack is down for a moment; a re-run of the job fixes it.

**Optional**

- If short Slack outages do cause red nights, add one retry for network errors and 5xx answers. Not needed now.

**Documentation:** `docs/test-strategy.md` and `CLAUDE.md` match the behaviour. No ADR is needed, D5 covers it.

**Worker's skill record:** complete, with evidence for each skill.

**Skills used in the review:** `security-and-hardening`, `ci-cd-and-automation`, `test-driven-development`, `code-review-and-quality`.

## Closing review: APPROVED

Reviewed at `4c76075`; only this card changes. No findings.

- Nightly [51289711063](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063), read on GitHub: started by hand on `main` at `b07c0e3`, all nine jobs green. The log of `notify-slack` says "Posted to Slack." and shows the webhook only as `***`.
- The message in the channel and its two links: confirmed by the owner on 2026-12-23. The reviewer has not seen the channel. Both addresses answer 200.
- The unit tests of the pipeline scripts pass, 81 of 81. No webhook URL is in the repository.
- A message for a failed night is still not seen in Slack, as the card says. Accepted: the unit tests cover its text, and the cancelled run of round 1 proved that the job runs when others do not succeed.

**Skills used in the review:** `code-review-and-quality`, `documentation-and-adrs`.
