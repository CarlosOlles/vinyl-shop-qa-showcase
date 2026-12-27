## Review report (round 3): APPROVED

Reviewed at `b6a7bcf`. No blocking finding. The required points of rounds 1 and 2 are fixed.

- **Address in the log:** the same 30 attacks of round 2 were repeated against the script, and none printed any part of the false address. The two with a broken chunk, which printed it before, now give `it answered 404`. Bodies that are cut, left hanging or falsely compressed also give only the status, without a stack trace. All 30 fail the job. No answer with an error status, redirects included, is sent a second time.
- **Codes of Slack:** `invalid_payload` and the like are still shown.
- **The new test can fail:** without the `.catch`, `prints only the status when the body of an error cannot be read` is the one test that fails.
- **The retry:** in round 1, no retry, three tries, and following a redirect each made at least one test fail. That code has not changed since.
- **Tests run:** `node --test .github/scripts/*.test.mjs`: 113 of 113 pass (Node 24.22.1).
- **`pr-gate`:** still running on `b6a7bcf` when this was written. The merge waits for it on the last commit of the branch, which also has `main` with C10.
- **Documents:** `docs/test-strategy.md` describes the second try and when the job fails. No document describes the text of the error.
- **Scope:** only owned paths changed, and there are no secrets. The skill record has evidence.
- Nothing was sent to the real Slack, and no nightly was started by the review.

**Skills used in the review:** code-review-and-quality, security-and-hardening, test-driven-development, source-driven-development, ci-cd-and-automation.

---

## Review report (round 2): CHANGES_REQUESTED

Reviewed at `eed9802`. Both points of round 1 are fixed, and accepting only a short code is a better rule than the one I proposed. One path still prints the webhook address.

### Required

1. **An error answer that breaks while its body is read can print the address** (`.github/scripts/slack-message.mjs`, `await response.text()` in `post`). The call is outside the `try`, so its error is not caught and Node prints all of it. When the body has a wrong chunk size, the error of `fetch` has a `data` field with the raw bytes of the answer. Checked with a local server that answered a 404 with `Transfer-Encoding: chunked` and the line `ZZ https://other.test/services/...` in place of a chunk size. The log had:

   `data: 'ZZ https://other.test/services/T0FAKE/B0FAKE/FAKEsecretPATH\r\n'`

   The same happens in `main`, so it is not new, and it is very unlikely with the real Slack. It is required because the criterion says "never", the rule at the top of the file says that no error of `fetch` is printed, the logs are public, and the fix is one line. In round 1 I called this path not blocking and wrote that the address is not printed. That was wrong: I had only tried a body that stops.

   **Fix:** treat a body that cannot be read as a body without a code, for example `await response.text().catch(() => '')`. The log then says `it answered 404`, without a stack trace, and the job still fails with one request. I tried it in a copy: no attack of the list below printed the address, and the 19 tests of the file passed.

   **Test:** an answer with a broken chunk that has `FAKE-PATH` in it. Check the exit code, one request, the status in the log and no `FAKE-PATH`, and see it fail before the fix.

### Checked

- 30 attacks with a false address against a local server, or without one. Only the two with a broken chunk printed it. The others: 301, 302 and 308 with the address in `Location` and in the body; 400, 403, 404, 410, 429, 500 and 503, with the address alone, after a code, on a second line, in JSON and in HTML; the address in the reason phrase; a body that is closed, reset or left hanging half way; a false gzip; an answer that is not HTTP; a wrong header; a connection closed, reset or without an answer, in both tries; refused, DNS and TLS errors; and addresses that are not valid.
- Valid codes, such as `invalid_payload` and `channel_is_archived`, are still shown.
- `node --test .github/scripts/*.test.mjs`: 112 of 112 pass (Node 24.22.1).
- Only owned paths changed. The skill record is complete.
- Nothing was sent to the real Slack, and no nightly was started.

The criterion about the webhook address is unticked until this is fixed. `pr-gate` was not seen green in this round. Pull request 159 is merged, so only this point holds the merge.

**Skills used in the review:** code-review-and-quality, security-and-hardening, test-driven-development, source-driven-development, ci-cd-and-automation.

---

## Review report (round 1): CHANGES_REQUESTED

Reviewed at `66be50d`. The retry itself is right. One change is required, in how a redirect is reported.

### Required

1. **The log can show the webhook address after a redirect** (`.github/scripts/slack-message.mjs`, last line of `post`). This is new in this change. With `redirect: 'manual'`, a 3xx answer reaches `if (!response.ok)`, which prints the first 100 characters of its body. The body of a redirect often repeats the address. Checked with a local server that answered a 302 with the usual text of Express:
   - `main`: `the request failed (TypeError)`
   - this branch: `it answered 302 Found. Redirecting to https://other.test/services/FAKE-PATH`

   An HTML body with a link, with status 301, gives the same result. It breaks the criterion "The webhook address never appears in the log" and the rule at the top of the file. The logs of this repository are public, and the masking of GitHub is not enough: it looks for the exact secret, so an address with another host, or cut at 100 characters, may not be masked. It is unlikely that Slack does this, but whoever has the address can post to the channel.

   **Fix:** for a 3xx answer, return only the status, without the body and without the `Location` header. Keep the body for the other errors, where `no_service` is useful.
2. **The redirect test does not check the log.** `does not follow a redirect` uses an empty body and looks only at the exit code and the number of requests, so it passes with the leak. Give the answer a body and a `Location` that contain `FAKE-PATH`, check that the output has the status and not `FAKE-PATH`, and see it fail before the fix.

### Not blocking

- **FYI, already in `main`:** if Slack sends an error status and then stops in the middle of the body, `response.text()` throws outside the `try`. The job fails, as it should, but with a stack trace instead of the short reason. The address is not printed.

### Checked

- A redirect fails the job, is not followed and is not tried again (302 and 301, one request each).
- Mutations in a copy of the script: no retry, three tries, `redirect: 'follow'` and `redirect: 'error'` each make at least one test fail.
- `node --test .github/scripts/*.test.mjs`: 111 of 111 pass (Node 24.22.1). `traceability-check.mjs` passes. `pipeline-checks`, which includes `actionlint`, is green in the pull request; `build-and-smoke` and `contract` were still running, so `pr-gate` was not seen green.
- Both tries take about 25 seconds at most, and the limit of `notify-slack` is 5 minutes.
- `docs/test-strategy.md` describes the new behaviour correctly. Leaving `CLAUDE.md`, the README and the changelog unchanged is right.
- Only owned paths changed, and there are no secrets. The skill record is complete and has evidence.
- Nothing was sent to the real Slack, and no nightly was started.

The criterion about the webhook address is unticked until point 1 is fixed.

**Skills used in the review:** code-review-and-quality, security-and-hardening, test-driven-development, source-driven-development (`redirect` in MDN), ci-cd-and-automation.

---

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
- [x] `pr-gate` is green. (The merge waited for it on the last commit of the branch.)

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

## Handoff (round 2)

**Required 1, the address in the log: fixed.** After an error status, the log now shows the body only when all of it is a short code in small letters and `_`, such as `no_service`. Every code in Slack's page about Incoming Webhooks has that form. Any other body is left out, and only the status is printed. This is wider than the 3xx answers of the report, because other answers had the same problem, also in `main`: a 404 with the body `Cannot POST /services/...`, the usual text of Express, printed the address too. The `Location` header is never printed.

**Required 2, the redirect test: fixed.** Its answer now has the address in the body and in `Location`, and the test checks that the log ends with the status and does not have `FAKE-PATH`. A new test does the same for the 404. Both failed before the fix, with the address in the output. The redirect still fails the job, with only one request.

**Not blocking, left as it is.** An error answer that is cut in the middle of its body still ends with a stack trace. Checked with a local server: the job fails and the address is not printed.

**Tests.** `node --test .github/scripts/*.test.mjs`: 112 of 112 pass. No workflow changed since `actionlint` passed. Nothing was sent to the real Slack.

**Documents.** No change: none of them describes the text of the error.

**Skills used**
- test-driven-development: both tests were seen to fail before the fix.
- security-and-hardening: the answer of the server is untrusted, so the log accepts a known form instead of rejecting known problems. That is how the 404 was found.

## Handoff (round 3)

**Required 1, a body that breaks while it is read: fixed.** `response.text()` now has `.catch(() => '')`, so a body that cannot be read counts as a body without a code. The log says only `it answered 404`, the job fails and there is one request. The check of round 2 was not enough: it only cut the body, and the address appears when the chunk size is wrong.

**Test.** `prints only the status when the body of an error cannot be read` answers with the broken chunk of the report. It failed before the fix, with the address in `data`. It looks for each part of the address in stdout and stderr together. It then passed 15 times in a row.

**The other awaits of the path that posts**
- `fetch` is inside the `try`, and its error only gives its code or its name.
- `wait` between the two tries has no address and nothing that rejects it.
- The `await post(...)` of the command has no error left to receive from the two above.
- The body of a good answer is never read. It was checked that a broken one does not end in an uncaught error.

A local server gave 25 bad answers to the script, with a false address in each one: broken chunks with status 200, 204, 302, 404 and 500, bodies that are cut or hang, a false gzip, an answer that is not HTTP and wrong headers. None printed any part of the address or a stack trace, and no answer with an error status was tried again.

**Tests.** `node --test .github/scripts/*.test.mjs`: 113 of 113 pass. Nothing was sent to the real Slack.

**Documents.** No change: none of them describes the text of the error.

**Skills used**
- debugging-and-error-recovery: the leak was reproduced first, and then the same cause was looked for in the rest of the path.
- test-driven-development and security-and-hardening were loaded in round 2 and followed again: the test failed first, and the answer of the server is untrusted.
