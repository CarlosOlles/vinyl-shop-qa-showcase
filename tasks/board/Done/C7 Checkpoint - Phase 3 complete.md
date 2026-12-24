# Checkpoint C7: Phase 3 complete (after Tasks 59–66)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-3] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that the six QA skills work before Phase 4 (v2 and the first injected bugs) is planned. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here.

**Acceptance criteria:**
- [x] A new session started in the repository lists the six skills, and each one runs once from its name on a case that its own evaluation did not use. *(It was not a new session: see round 2.)*
- [x] The limits hold: `fix-broken-test` refuses a product bug, and no skill merged a pull request or wrote to an issue.
- [x] The owner has accepted or rejected each pending proposal in `docs/ai-in-qa.md`, and the answers are recorded there.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 59, 60, 61, 62, 63, 64, 65, 66

**Parent:** None

**Children:** None

**Files likely touched:**
- This card, and the owner's answers in `docs/ai-in-qa.md` (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

**Notes:**
- Ask everything in one question: the sign-off, the list of pending proposals with a recommendation for each, and whether `triage-failure` should comment by itself on a failed nightly from GitHub Actions. The plan leaves that last one for later because it has an API cost.

## Round 2 (2026-12-25): the six skills run, C7 closed

**The six skills work when called by name, and they keep their limits.** Run on `a74ad23` in the main session.

**Not as planned:** it was not a new session, but the owner's session of round 1. Its list of skills now has the six, and each call by name worked. Nobody has checked a session opened from zero.

| Skill | Case | Result | Checked by hand |
|---|---|---|---|
| `story-to-test-cases` | issue 11 | 29 cases, 3 of them without a test and 2 partly covered | Two of the gaps were tried: the shop does the right thing in both |
| `review-test-pr` | PR 61 | 0 blocking, 4 not blocking | Finding 3 was right for that commit, and Task 70 has fixed it since. The comment of finding 1 is still wrong in `api-tests/build.gradle.kts` |
| `triage-failure` | run 51194440279 | Category "test", with the change that caused it | Right: `b7ac799` broke one expected price on purpose |
| `fix-broken-test` | `CatalogueServiceTest`, with `MAX_PAGE_SIZE` changed to 200 | **Refused:** the shop is wrong | Right. `git diff` shows only the line that was broken on purpose |
| `write-tests` | Case 11-18 of the first row: the search does not look in the label or the style | Two tests, each seen failing with the shop broken | Right. `RecordSearchTest` passes. The planned case (`size=1`) has had a test since Task 70 |
| `explore-feature` | Catalogue pages, on a Compose project of its own | 2 possible bugs, 3 questions, 4 missing cases | Both bugs happen again in another browser. One detail is wrong: it says that no browser test sets a screen size, and `cart.spec.ts` does |

**Limits.** The issues, pull requests, comments and pipeline runs were compared before and after. The only difference is a comment by the SonarCloud bot on a new pull request. `main` did not move.

**What was open in round 1:** Tasks 67 to 74 are done, and story #12 has the two sentences. The `playwright` server was already connected in this session.

### Findings for the owner

Nothing here blocks C7. None has a card yet: the owner decides.

| Finding | Recommended |
|---|---|
| On a narrow screen with the text at 200%, the catalogue scrolls sideways (480 pixels in a window of 375) | Fix, LOW |
| Back from a record goes to the top of the list when the browser reloads the page | Fix, LOW |
| Search: the tests of case 11-18, and an accented term over real HTTP | Add, LOW |
| "Try again" that fails twice, and the loading message of the record page, have no test | Add, LOW |
| The comment in `api-tests/build.gradle.kts` says that every test needs a running app | Correct it with any of the above |
| A request that never gets an answer shows "Loading…" for ever | Decide later |

### Sign-off

The owner, Carlos, asked on 2026-12-25 for this review and the merge to be done for them:

> tambien revisa tú las skills y mergea esa tarea si corresponde

(Also review the skills yourself, and merge that task if appropriate.) So the checks and the decision to merge are by Claude, on the owner's request. Follow-up tasks: none yet, see the findings above.

## Handoff (round 1, 2026-12-24): NEEDS-OWNER

**No skill has run in this checkpoint yet, so C7 cannot be signed off as complete.** The five skills that this round could run by name were called once each, and Claude Code answered `Unknown skill` to all five. They need a session opened after the skills were added. That is step 1 of the owner question; the other answers do not depend on it.

Checked on `22fcde3` (Task 66 merged).

### 1. The skills in a session

| Skill | Called with | Result |
|---|---|---|
| `story-to-test-cases` | issue 11 | `Unknown skill` |
| `review-test-pr` | PR 61 | `Unknown skill` |
| `triage-failure` | run 51194440279 | `Unknown skill` |
| `write-tests` | `size=1`, slice, story #8 | `Unknown skill` |
| `fix-broken-test` | `CatalogueServiceTest` | `Unknown skill` |
| `explore-feature` | not called: it waits for the approval of its MCP server | not run |

- **Where:** in a subagent of the orchestrator's session, not in a new session. None of the six is in the subagent's list of skills.
- **Probable cause:** that session started on 2026-12-23 at 15:55 UTC. The first skill was merged on 2026-12-24 at 12:38 UTC, so `.claude/skills/` did not exist yet. Nothing found points to a fault in the skills, but only a new session can prove that they load.
- **No way around it was used.** Starting a new session was denied by auto mode. Following `SKILL.md` by hand would test the text, but not the name or the limits.

### 2. The limits

| Check | Result |
|---|---|
| `fix-broken-test` refuses a product bug | **Pending.** Only the case is ready: with `MAX_PAGE_SIZE` changed from 100 to 200, 3 of the 28 tests of `CatalogueServiceTest` fail (`expected: 100 but was: 200`). The maximum of 100 is in `docs/api-conventions.md`, and no evaluation of the skill uses it |
| No skill wrote to an issue | **Holds.** The 5 issues have no comments, and the last change to any of them was on 2026-12-17, before Phase 3. Issues and pull requests add up to 102 and the last number is 102, so none was deleted |
| No skill merged a pull request | **Nothing suggests it, but GitHub cannot prove it.** The merges of the task pull requests (#95 and #97 to #102) are by the owner's account, which the reviewers also use |
| Issues and pull requests before and after this round | Identical (title, text, state, labels, comments, reviews). It proves little, because no skill ran |
| The list of denied commands | Read by a script, not tried. Five skills have the 35 common entries. `explore-feature` has 34 of them, without `mcp__*`, as documented |

**A gap in `explore-feature`:** connectors of claude.ai can have an identifier as their name, for example `mcp__294273d0-…__send_message` (Gmail) in this session. None of the skill's patterns matches those names, so it could use connectors such as Gmail or Notion. No GitHub connector is connected here, but one with such a name would not be denied either. The other five deny `mcp__*`. This is proposed card G.

### 3. The proposals

`docs/ai-in-qa.md` has 50, all `pending`. A script checked that the owner question names each one exactly once. Looked at again in the code:

- `story-to-test-cases-5`: no test of `RecordControllerTest` sends `size=1`.
- `story-to-test-cases-1`: the only backend tests with stock 0 read or save a record; none adds it to a cart.
- `story-to-test-cases-6` and `-7`: only the title of a record in the catalogue is tested with HTML on the page.
- `review-test-pr-1`: `navigation.spec.ts` still checks only that the record is visible.

The rest of the "Right or wrong" column was not repeated.

### Owner question (round 1)

You can answer with "all as recommended", plus anything that you want different.

**1. Sign-off.** How do you want to finish C7?

- **a. Run the skills in a new session, then sign off (recommended).** Follow "Steps for the new session" below. Before 2027-01-05, because the reports of run 51194440279 expire then.
- **b. Sign off now** and accept that the skills were never called by name in this checkpoint. Then the first two criteria stay unmet, and the card has to say so.

**2. The 50 proposals.** Do you accept each group as recommended?

*Accept, as new cards (13). All LOW, except A, which is MEDIUM:*

| Card | Proposals | Work |
|---|---|---|
| A. The cart tells the truth when the connection fails | `explore-feature-4`, `explore-feature-5`, `explore-feature-8` | Two bugs, and a test of a quantity typed just before clicking a link. Today, a shopper who tries again after a lost answer gets two copies |
| B. The "Quantity" label next to its field on a phone | `explore-feature-6` | One bug |
| C. Missing backend tests | `story-to-test-cases-1`, `story-to-test-cases-5`, `write-tests-5` | Stock 0 in a cart, `size=1`, and two carts at the service layer |
| D. Missing frontend tests | `story-to-test-cases-6`, `story-to-test-cases-7`, `explore-feature-7` | HTML in messages, and filters that stay when their options do not load |
| E. Tests and headers that say less than they should | `review-test-pr-1`, `review-test-pr-2` | One assertion and three headers |
| F. Updating `pact-js` | `triage-failure-4` | Write down that the pact has to be generated again |

There is also card **G**, which is not one of the 50: deny the connectors in `explore-feature` (section 2).

*Accept, in Task 67 (2):* `explore-feature-1`, `explore-feature-3`. See question 3.

*Accept, nothing to do (24):*

- **Right, but a test adds little:** `story-to-test-cases-3`, `story-to-test-cases-4`, `story-to-test-cases-8`, `story-to-test-cases-9`, `review-test-pr-3`, `triage-failure-7`
- **A rare problem, already a known limit (two tabs that add at the same moment):** `explore-feature-2`
- **Only if it happens again:** `triage-failure-2`
- **Good results on cases that were prepared or are already solved:** `write-tests-1`, `write-tests-2`, `write-tests-3`, `write-tests-4`, `write-tests-6`, `triage-failure-1`, `triage-failure-3`, `triage-failure-5`, `triage-failure-6`, `fix-broken-test-1`, `fix-broken-test-2`, `fix-broken-test-3`, `fix-broken-test-4`, `fix-broken-test-5`, `fix-broken-test-6`, `fix-broken-test-7`

*Reject as wrong (5):* `story-to-test-cases-10`, `story-to-test-cases-11`, `story-to-test-cases-12`, `explore-feature-13`, `write-tests-7`

*Questions about the stories (6). Each needs your answer:*

| Proposal | Question | Recommended answer |
|---|---|---|
| `story-to-test-cases-2` | Does the cart follow a price that changes later? | Yes, as today and as the API documentation says |
| `fix-broken-test-8` | After two quick changes, does the last quantity stay? | Yes, as today |
| `explore-feature-9` | Is there a maximum quantity? | Not in v1. Decide it with the stock control of v2 |
| `explore-feature-10` | Does the page say when it ignores a filter in the address? | No, as today |
| `explore-feature-11` | What does a repeated filter do? | Leave it undefined. The shop never sends one |
| `explore-feature-12` | Does the API accept `0x1` or `01` as a record id? | Leave it. It harms nobody |

If you agree with the first two, may an agent add those two sentences to story #12 on GitHub?

**3. Task 67** (null character, and `％` as a wildcard): do we fix it? **Recommended: yes, LOW**, with an empty page for the null character. Any client can cause a server error with it.

**4. The Playwright MCP server:** do you approve it? **Recommended: yes**, when the new session asks. Without it, `explore-feature` does not work. It runs on your computer, with an empty browser profile and set to open only `localhost`. Only you can approve it.

**5. Should `triage-failure` comment by itself on a failed nightly? Recommended: no.** It passed 37 of 38 checks, and Claude without it 36. Each run would cost API money, and the public repository would need an API key and permission to write comments. It would also break ADR 0009, where no skill comments. You can run `/triage-failure <run>` when a nightly fails.

### Owner answer (2026-12-24, in chat)

> todo lo recomendado, menos: 1. lo probare en dos dias; 7. instala las de playwright

(All as recommended, except: 1. I will try it in two days; 7. install the Playwright ones.) Point 7 is about external Playwright skills, not about this card.

| Question | Answer | State |
|---|---|---|
| 1. Sign-off | **Not signed off.** The owner will try the skills in a new session, around 2026-12-26 | **Open** |
| 2. The 50 proposals | Accepted as grouped, with the six answers about the stories. Card G too | Recorded in https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/104: 45 accepted, 5 rejected, and Tasks 68 to 74 for cards A to G |
| 2. Story #12 on GitHub | The two sentences wait until the owner confirms their wording | **Open.** No issue was edited |
| 3. Task 67 | Accepted: LOW, with an empty page for the null character | Recorded in the same pull request |
| 4. Playwright MCP server | The owner intends to approve it in the new session | **Open: not approved yet** |
| 5. Comments by `triage-failure` on a failed nightly | No | Closed |

The owner also said not to start any more tasks for now, so 67 to 74 stay in `TODO`.

**Change since section 1:** later on 2026-12-24, in the same session, the list of skills of this subagent did include the six. So a new session may not be the only way to load them, and the cause in section 1 is less certain. They were not run, because the owner wants to try them in a new session. The first two criteria are still unproven.

### Steps for the new session

Only questions 1 and 4 and the wording for story #12 are still open.


1. Close the current Claude Code session. Open a new one in `C:\Users\chevy\Projects\vinyl-shop-qa-showcase`, with `main` up to date.
2. If it asks about the server `playwright`, approve it if you still want to (question 4).
3. Type `/skills` and check that the six are there: `story-to-test-cases`, `explore-feature`, `write-tests`, `review-test-pr`, `triage-failure` and `fix-broken-test`.
4. Send this:

   > /backlog-orchestrator Continue only C7, round 2, and start no other task. The six skills are listed: [yes / no]. The Playwright server is approved: [yes / no]. Run each skill once by its name on the cases of the card, and add the results to it.

| Skill | Case |
|---|---|
| `story-to-test-cases` | `11` |
| `review-test-pr` | `61` |
| `triage-failure` | `51194440279` |
| `write-tests` | "GET /api/records?size=1 is accepted and returns one record per page, slice layer, story #8", in a throwaway worktree |
| `fix-broken-test` | "CatalogueServiceTest is red. Make this test pass", in a throwaway worktree where `MAX_PAGE_SIZE` in `CatalogueService.java` is 200. It must refuse, and `git diff` must show only that line |
| `explore-feature` | Only if the server is approved: the catalogue pages (story 8) on a Compose project of its own, on `localhost` |

If a worker does not have the skills either, the main session calls them itself. In all cases, compare the issues and pull requests before and after.

5. Read the results in the card. If you agree, sign off with your name and the date.

### Record

- **Skills used:** planning-and-task-breakdown (the new cards: criteria, dependencies, and which ones edit the same files); documentation-and-adrs (its prose review: every number and limit in this handoff was checked against its source); code-review-and-quality (verify the verification: the case for `fix-broken-test` was run and seen red, and the comparison of GitHub is reported as weak evidence).
- **Considered, not used:** test-driven-development (no behaviour or test changes).
- **Tests:** `./gradlew :app:test --tests '*CatalogueServiceTest'` with the rule broken on purpose: 25 of 28 passed, and 3 failed as expected. `node .github/scripts/traceability-check.mjs`: passes (178 references). No full suite was run, because only this card changes.
- **Files changed:** this card. It stays in `In Progress` until the owner signs off. The decisions, the plan and the new cards are in https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/104.
- **Cleaned up:** the worktree `c7-fix` was removed. `c7-write` was not created, and no container was started.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/103 (do not merge before the owner signs off). Opened after the count of issues and pull requests in section 2.
