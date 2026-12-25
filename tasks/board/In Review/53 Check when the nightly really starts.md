# Task 53: Check when the nightly really starts

**Priority:** LOW

[tag:phase-1] [tag:ci] [tag:docs] [tag:XS]

**Description:** Proposed by checkpoint C6 and accepted by the owner on 2026-12-23. `docs/test-strategy.md` says that the nightly "starts shortly after 02:00 in Madrid", but the first scheduled run ([51273134268](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51273134268)) started at 07:10 UTC, six hours after its time of 01:07 UTC. GitHub does not guarantee the start time of a schedule, and one run is not a pattern. That run was also earlier than the Slack secret and GitHub Pages, so no scheduled run has published the report and posted to Slack yet.

**Acceptance criteria:**
- [x] The start times of at least three scheduled runs are recorded in this card. (It was five; the owner accepted three on 2026-12-24.)
- [x] The documents and the comments in `nightly.yml` say what really happens, or the schedule changes, with the reason written down.
- [x] A scheduled run has published the report and posted to Slack without anyone starting it.

**Verification:**
- [x] `gh run list --workflow nightly.yml --event schedule` shows the runs in the card.
- [ ] The owner confirms that the Slack message of a scheduled run arrived.

**Dependencies:** 35, 36, 37

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`, `CLAUDE.md`
- `.github/workflows/nightly.yml` (only if the time changes)

**Estimated scope:** XS, spread over at least three nights


## Handoff (2026-12-25)

| Scheduled run (01:07 UTC) | Started | Report on Pages | Slack job |
|---|---|---|---|
| [51273134268](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51273134268) | 2026-12-23 07:10 UTC | not published | passed, but posted nothing: the secret did not exist yet |
| [51535057514](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51535057514) | 2026-12-24 07:21 UTC | published | posted |
| [51748726482](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51748726482) | 2026-12-25 07:37 UTC | published | posted |

- **Result:** every run started six to six and a half hours late. The documents and the comment in `nightly.yml` say so. The schedule does not change, because GitHub guarantees no time.
- **Waiting for the owner:** confirm that the Slack message of the run of 2026-12-24 or 2026-12-25 arrived. A green job only shows that Slack accepted it.
- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/127


## Review (round 1, 2026-12-25): APPROVED, waiting for the owner

Reviewed commit `c5aa991`. No blocking finding. The card stays in `In Review` and the pull request is not merged until the owner confirms the Slack message.

**Checked independently (read-only `gh`)**

| Scheduled run | Created (UTC) | Delay from 01:07 | `publish-report` | What the Slack step logged |
|---|---|---|---|---|
| 51273134268 | 2026-12-23 07:10:18 | 6 h 3 min | skipped | the secret is not set, nothing was posted |
| 51535057514 | 2026-12-24 07:21:29 | 6 h 14 min | deployed | "Posted to Slack." |
| 51748726482 | 2026-12-25 07:37:30 | 6 h 30 min | deployed | "Posted to Slack." |

- **Runs:** all three have the event `schedule`, attempt 1 and the conclusion `success`. The list has no other scheduled run. "Six to six and a half hours" and "between 07:10 and 07:38" are right.
- **Criterion 3:** met by the second and third runs. GitHub also lists a Pages deployment for each.
- **GitHub documentation:** the link and its `schedule` section exist. It says that runs can be delayed or dropped under load, and promises no start time.
- **Other documents:** none still gives the old time as a fact. The project plan has "e.g. 02:00 Madrid" as the original intention, and closed cards are history.
- **Scope:** only owned paths changed, and only comment lines in `nightly.yml`. No secrets in the diff.
- **Tests:** `node --test .github/scripts/*.test.mjs` 108 of 108; `traceability-check.mjs` passes. The Gradle, frontend and browser suites were not run, because no code changed.

**Findings, none blocking**

1. **Optional, handoff:** the first run has "passed" under "Slack job", and the text says that a green job shows that Slack accepted the message. That is not true for this run: without the secret the job passes and posts nothing. The log line "Posted to Slack." is the evidence, and only the second and third runs have it.
2. **Optional, handoff:** the "Skills used" record is missing. The gap does not show in the result: the GitHub documentation is linked and says what the text claims.

**Before merging:** the owner confirms the message of 2026-12-24 (about 08:25 in Madrid) or 2026-12-25 (about 08:41), `pr-gate` is green on the last commit, and the line of 53 in `tasks/plan.md` is ticked when the card moves to `Done`.

**Skills invoked:** `documentation-and-adrs`, `ci-cd-and-automation`; `code-review-and-quality` was preloaded.
