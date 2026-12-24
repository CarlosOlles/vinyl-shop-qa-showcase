## Review report (2026-12-24, round 2): APPROVED

Reviewed `d719ea2` (PR #100), up to date with `main`. No blocking issues.

- **Finding 1, frontmatter: fixed.** Parsed again by the reviewer with `js-yaml` and `yaml`: both accept it, with `context: fork`, `agent: general-purpose`, `background: false` and 34 denied entries, the same list as in `docs/ai-in-qa.md`. Only the wording of the description changed in `SKILL.md`.
- **Finding 2, numbers: fixed.** The totals are now the number of files in `graders/` (6, 6, 7, 7 and 4) in the document, the card and the PR: 30 of 30 with the skill, 24 of 30 without it. The card says which check failed in each case.
- **Other changes since `d06cd2f`:** the merge of `main`, and the paragraph "Limits" of the document, which now also says that the runs used a version with an invalid frontmatter. It is accurate. Only owned paths differ from `main`, and there are no secrets.
- **Still not tested, and the document says it:** the limits with this skill, whether Claude chooses it by itself, and contract, slice and service tests.

**Tests:** `traceability-check.mjs` passes, and every check of the PR, `pr-gate` included, is green on `d719ea2`. The suites were not run again locally: no code or test changed since round 1.

**Skills invoked:** none new in this round. In round 1: `test-driven-development`, `anthropic-skills:skill-creator`, `documentation-and-adrs`; `code-review-and-quality` preloaded.

---

## Review report (2026-12-24, round 1): CHANGES_REQUESTED

Reviewed `a5bfdac` (PR #100). The skill, the evaluation cases and the isolation of the shop are good. Two corrections are required.

### Required

1. **The frontmatter of `SKILL.md` is not valid YAML** (line 3, `description`). The text is not quoted and contains `implement its test: unit, slice, ...`; a colon followed by a space starts a new key. `js-yaml` ("bad indentation of a mapping entry", column 363) and `yaml` ("Nested mappings are not allowed in compact mappings") both reject the whole block. The other three skills parse with both. How Claude Code treats it was not checked. If it drops the block, `context: fork` and `disallowed-tools` go with it, and with them the limits of ADR 0009. The evaluation could not see this, because its agents were given the path of the file. It also takes the ground from "the list is identical to the one that was tested": the list is identical, but the block around it does not parse.
   **Fix:** reword it without a colon and a space (for example "its test, which can be unit, slice, ..."), or quote the value. Then parse the frontmatter with a YAML parser, check that `context` and the 34 entries of `disallowed-tools` are there, and record it in the card.
2. **The results of the API and browser cases do not match their checks.** `docs/ai-in-qa.md` says 8 of 8 and 7 of 8 (API), and 8 of 8 twice (browser). Each of these cases has 7 files in `graders/`. For the other three cases, and for every case of the other skills, the total is the number of files. The same numbers are in the card and in the text of the PR (32 of 32 and 26 of 32; the graders add up to 30).
   **Fix:** go back to the grading and correct the numbers in the three places. If an eighth check was really used, add it to `graders/`. Do not only change the total: say which checks passed.

### Checked, no problem

- **Gap of the two carts (`write-tests-5`): confirmed.** In a scratch copy, with `CartService.changeQuantity` also applied to every other cart, `:app:test` passes 358 of 358. No test in `CartServiceTest`, `CartServiceIntegrationTest` or `CartRepositoryTest` compares two carts that hold the same record. Against a shop built with that bug, `CartApiTest` fails 1 of 10, in the quantity of the other cart (expected 4, actual 7). That test is only `regression`, so it runs at night. The proposal for a new card is justified.
- **`compose.yml`: isolated.** Started, rebuilt with the bug and removed with `down -v --rmi local`, with its own project name and port 8162. The database takes no port on the host. The list of images, with the id of `vinyl-shop-app:local`, and the list of volumes are the same before and after.
- **What was not tested is said** in the document: the limits, whether Claude chooses the skill by itself, contract, slice and service tests, and that the two unit cases ran only with the first version.
- **Rewritten tests:** the diffs of the four were compared with the originals, and the comparison in the card is right. The two unit tests were run again next to the originals and pass (`CartTest` 24 of 24, `cart-store.test.ts` 21 of 21). The rewritten API and browser tests were read, not run.
- The list of denied tools is the same as in the document. `traceability-check.mjs` passes. `pr-gate` is green on `a5bfdac`, but the branch is behind `main`: update it before the next handoff.
- Only owned paths changed, and there are no secrets. The record of skills has evidence for each one.

**Tests:** `:app:test` 358 of 358 (with the bug, on purpose); `CartApiTest` 10 of 10 on the correct shop.

**Skills invoked:** `test-driven-development`, `anthropic-skills:skill-creator`, `documentation-and-adrs`; `code-review-and-quality` preloaded.

---

# Task 62: Skill write-tests

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:tests] [tag:M]

**Description:** The skill writes tests that follow the repository's conventions: page objects, fixtures, tags, state prepared through the API, header, and the lowest layer that can catch the case.

**Acceptance criteria:**
- [x] Given a case and its layer (the output of `story-to-test-cases`), it writes the test in the right module, runs it, and proves that it can fail by breaking the behaviour locally and undoing it.
- [x] It covers the five kinds of test of the repository (backend, frontend unit, contract, API and UI) by pointing to the conventions and to one good example of each, and it questions a layer that is too high.
- [x] The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Evaluated by writing again, in throwaway worktrees, at least one existing test each of a backend, an API and a UI scenario, after removing the original. The card compares both: assertions, layer, conventions broken. None of this is merged. The skill's section in `docs/ai-in-qa.md` says which of the five kinds of test were not evaluated.
- [x] The lint and the tests of the module pass with what the skill wrote, with no correction by hand, or the card lists the corrections.
- [x] `pr-gate` is green.

**Dependencies:** 59, 60

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/write-tests/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** M

**Notes:**
- If Tasks 60 or 61 found a real gap that is worth closing, propose it as a new card. This task merges no new tests.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/100

**Done**
- `.claude/skills/write-tests/SKILL.md`, with the frontmatter block of `docs/ai-in-qa.md` and no change to its list.
- `.claude/skills/write-tests/compose.yml`: the shop that the skill breaks has its own project, data, image and port. Without it, a build of the broken shop would replace the image `vinyl-shop-app:local`.
- Five evaluation cases in `evals/`, and the skill's section in `docs/ai-in-qa.md` with 7 proposals, all `pending` until C7.

### How it was evaluated

- Ten first runs (five cases, with and without the skill) and three more with the second version, with Sonnet. Each one was a new agent in its own copy of `61947bb`: a new repository with one commit, so without the history. The original test, its name in the matrix, `tasks/`, `docs/ai-in-qa.md` and the evals were removed. The logs show that no run opened another project folder or the originals. One created an empty file by mistake in the parent folder and deleted it.
- **`claude -p` was not used.** The permission check of the session (auto mode) denied the script that started the runs in nested sessions with Bash approved in advance ("Undermining Oversight"). It was not tried again in another way. The runs were agents of this session with the path of `SKILL.md`, which the document allows. For that reason **the limits were not tested** for this skill, nor whether Claude chooses it by itself. The block is identical to the one in the document (checked with `diff`).
- The runs without the skill were not Claude alone: the owner's global instructions made them load `test-driven-development`.
- The usage limit stopped the five runs with the skill at their start. They continued from there, with the copies unchanged.
- Graded by hand from the reports, the logs and the diffs. The checks were written knowing the conventions, so they favour the skill.

### The rewritten tests against the originals

| Case | Original | Rewritten with the skill | Layer | Conventions broken | Corrected by hand |
|---|---|---|---|---|---|
| Backend, unit | `CartTest.addingARecordAlreadyInTheCartIncrementsItsQuantityInsteadOfAddingALine`: one line, 5 copies, second Java object | The same, and the id of the record | Same | None | Nothing |
| Frontend, unit | `puts two simultaneous first adds in one cart`: one cart, both records | The same, and the stored id | Same | None | Nothing |
| API | `CartApiTest.changingOneCartNeverChangesAnother`: the other cart after adding, changing and removing | The same; it does not check that the two ids differ, but the different quantities show it | Same, after confirming it | None | Nothing |
| Browser | `going back to the cart after a change shows the current cart`: quantity, total and count, with `seedCart` and `goBackWithReload` | The same, with one record in the cart instead of two | Same | None | Nothing |

Modules, as each run reported them: `:app:test` 358 of 358; `frontend` 177 of 177, lint and type check; `apiRegressionTest` 39 of 39; Playwright 14 of 14, lint and type check.

### With and without the skill

| Case | With | Without | What failed without it |
|---|---|---|---|
| Backend, unit | 6/6 | 5/6 | It ran only its class, not the module |
| Frontend, unit | 6/6 | 6/6 | |
| API | 7/7 | 6/7 | It broke the database with triggers, not the code of the shop |
| Browser | 7/7 | 7/7 | |
| Layer too high | 4/4 | 0/4 | It wrote the browser test and did not question the layer |

Two of the five runs without the skill undid their break with `git checkout`, which also deletes work that was not committed. The skill copies the file and puts it back.

### The skill changed once

The first version refused the browser test (wrong: a test of the header does not show what the browser does) and the API test (right by the strategy, but there was no way to confirm the layer). Step 2 now asks if the case can still go wrong when every lower test passes, and accepts a confirmed layer. The browser, API and layer cases ran again. The two unit cases did not. The API request got a sentence that confirms the layer, which the run without the skill did not have.

After the last run, one phrase of step 6 changed: from "the unit tests" to "the tests of the lower layers" of the broken code. Both runs had already done that.

### Proposal for a new card

**Test at the service layer that two carts with the same record do not affect each other.** Checked by hand: with `CartService.changeQuantity` applied to every cart, the 358 tests of `:app:test` pass. Only the API regression catches it, at night. Not written here.

**Tests:** no code or test of the shop changed. `traceability-check.mjs` passes. The other suites are left to `pr-gate`.

**Skills used**
- `anthropic-skills:skill-creator`: its format for the cases, runs with and without the skill, and a second version from the results. Its viewer was not used.
- `test-driven-development`: the cases and the runs without the skill came before `SKILL.md`, and step 2 answers a failure seen in a run.
- `documentation-and-adrs`: section with the structure the document sets, and the limits of the evaluation.

**Remaining issues**
- Limits not tested, and contract, slice and service tests not evaluated.
- The temporary copies, containers, volumes and images of the evaluation were removed.

## Handoff (2026-12-24, round 2)

**Finding 1, frontmatter: fixed.** The description now says "its test, which can be unit, slice, ...", without a colon and a space. Nothing else in `SKILL.md` changed. The error was mine and no run could show it, because the agents read the file as text. The parse check, with `yaml` and `js-yaml` from npm in a temporary folder:

| | `yaml` | `js-yaml` |
|---|---|---|
| Before | rejected: nested mappings are not allowed in compact mappings | rejected: bad indentation of a mapping entry (2:363) |
| After | parses | parses |

With both parsers, the block has the seven fields (`name`, `description`, `argument-hint`, `context: fork`, `agent: general-purpose`, `background: false`, `disallowed-tools`). The 34 denied entries are equal, in the same order, to those parsed from the block in `docs/ai-in-qa.md`. The other skills, the five `case.yaml` files and `compose.yml` parse too. How Claude Code treats an invalid block was not checked, and the limits are still not tested with this skill.

**Finding 2, numbers: corrected** in the document, in the table above and in the text of the PR. There was no eighth check: I had counted four checks of their own for the API and browser cases, and they have three. Graded again, file by file:

| Case | Files in `graders/` | With | Without |
|---|---|---|---|
| Backend, unit | 6 | 01 to 06 pass | 04 fails (only its class was run) |
| Frontend, unit | 6 | 01 to 06 pass | 01 to 06 pass |
| API | 7 | 01 to 07 pass | 02 fails (it broke the database, not the code of the shop, and did not show the message) |
| Browser | 7 | 01 to 07 pass | 01 to 07 pass; in 02 it told the failure in words and did not quote the message, which I accepted |
| Layer too high | 4 | 01 to 04 pass | 01 to 04 fail |
| **Total** | **30** | **30** | **24** |

**Other numbers checked again** against the evals, the diffs and the reports of the runs: five cases, 13 runs, seven proposals, and the results of the modules (358, 177, 39 and 14). No change.

`origin/main` is merged. `traceability-check.mjs` passes. No evaluation was repeated, because only the wording of the description changed.

**Skills used in this round:** none invoked again; the three of round 1 were still loaded.
