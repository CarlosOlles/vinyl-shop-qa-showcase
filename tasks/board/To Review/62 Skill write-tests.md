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
- [ ] `pr-gate` is green.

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
| API | 8/8 | 7/8 | It broke the database with triggers, not the code of the shop |
| Browser | 8/8 | 8/8 | |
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
