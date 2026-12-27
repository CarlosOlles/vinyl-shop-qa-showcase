# Task 105: Slack message tries again after a timeout

**Priority:** HIGH

[tag:phase-4] [tag:ci] [tag:slack] [tag:XS]

**Description:** On 27 December 2026 the nightly [52082266634](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52082266634) passed every test and was still red: Slack did not answer in 10 seconds, and `slack-message.mjs` tries only once. The same job, repeated by hand, posted in less than a second. The owner asked for one retry, merged before the scheduled nightly of 28 December.

**Acceptance criteria:**
- [x] When the request gets no answer (a timeout or a network error), the script waits a few seconds and tries once more. If the second try works, the job passes and its log still says that the first one failed.
- [x] When both tries fail, the job fails as today: a lost message must not go unnoticed.
- [x] An answer with an error code from Slack, such as a deleted webhook, is not tried again: the same request would get the same answer.
- [x] The webhook address never appears in the log.
- [x] A comment says why there is a retry and its known cost: if Slack got the first message without answering in time, it arrives twice.

**Verification:**
- [x] Unit tests cover the three cases against a local server, and were seen to fail without the change. They do not wait the real 10 seconds.
- [x] `node --test .github/scripts/*.test.mjs` and `actionlint` pass; the time limit of the `notify-slack` job still fits both tries.
- [x] Every document that describes the old behaviour is right.
- [ ] `pr-gate` is green.

**Dependencies:** 96

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/scripts/slack-message.mjs`, `.github/scripts/slack-message.test.mjs`
- `CHANGELOG.md` and the documents that describe the message, only if they need it

**Estimated scope:** XS

## Handoff (round 1)

**Change.** `post` in `slack-message.mjs` waits 5 seconds and sends the same message once more when the request gets no answer. The log then says `No answer from Slack: the request failed (TimeoutError). Trying once more.` If the second try fails too, the job fails as before.

**Decisions**
- A redirect is an answer, so it is not tried again. `fetch` now uses `redirect: 'manual'`, because `'error'` throws the same kind of error as a broken connection. The redirect is still not followed, and the log now shows its status.
- `SLACK_TIMEOUT_MS` and `SLACK_RETRY_DELAY_MS` exist only for the unit tests. The workflow does not set them.
- `nightly.yml` did not change: both tries take at most about 25 seconds, the whole job took 6 when it was repeated, and its limit is 5 minutes.
- An address that is not a valid URL is also tried twice. It only costs 5 seconds, so it has no special case.

**Tests**
- Without the change, the three new tests failed: a timeout and then an answer, a broken connection and then an answer, and two timeouts.
- The test of a rejected message (404) now also checks that there was only one request. That was already true before the change, so it was checked in another way: with a retry of error answers added for a moment, it failed, and so did the redirect test.
- `node --test .github/scripts/*.test.mjs`: 111 of 111 pass, on Node 24.22.1 (CI uses 24.24.0). `actionlint` 1.7.12 passes on `nightly.yml` and `pr.yml`. `traceability-check.mjs` passes.
- Nothing was sent to the real Slack, and no nightly was started.

**Documents.** `docs/test-strategy.md`, "Slack message", describes the second try. `CLAUDE.md`, the README and the plan are still right. The changelog did not change: it tells what a version brings, and this is a detail of the pipeline.

**Skills used**
- test-driven-development: the three tests were seen to fail before the change.
- incremental-implementation: one slice, tests first and then the script.
- ci-cd-and-automation: the time limit of the job was compared with both tries, and `actionlint` was run.
- source-driven-development: `AbortSignal.timeout` and `timers/promises` in the Node 24 documentation, `redirect` in MDN. MDN describes `manual` for browsers; that Node returns the real status was checked with a local server.
- git-workflow-and-versioning: one commit with only the files of this task.

**Pull request.** [#160](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/160)

**Remaining.** The box of `pr-gate` and the line of `tasks/plan.md` are for the reviewer.
