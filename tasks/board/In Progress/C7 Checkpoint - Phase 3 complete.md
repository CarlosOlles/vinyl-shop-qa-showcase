# Checkpoint C7: Phase 3 complete (after Tasks 59–66)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-3] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that the six QA skills work before Phase 4 (v2 and the first injected bugs) is planned. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here.

**Acceptance criteria:**
- [ ] A new session started in the repository lists the six skills, and each one runs once from its name on a case that its own evaluation did not use.
- [ ] The limits hold: `fix-broken-test` refuses a product bug, and no skill merged a pull request or wrote to an issue.
- [ ] The owner has accepted or rejected each pending proposal in `docs/ai-in-qa.md`, and the answers are recorded there.
- [ ] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [ ] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 59, 60, 61, 62, 63, 64, 65, 66

**Parent:** None

**Children:** None

**Files likely touched:**
- This card, and the owner's answers in `docs/ai-in-qa.md` (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

**Notes:**
- Ask everything in one question: the sign-off, the list of pending proposals with a recommendation for each, and whether `triage-failure` should comment by itself on a failed nightly from GitHub Actions. The plan leaves that last one for later because it has an API cost.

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

### Steps for the new session

1. Close the current Claude Code session. Open a new one in `C:\Users\chevy\Projects\vinyl-shop-qa-showcase`, with `main` up to date.
2. If it asks about the server `playwright`, answer what you decided in question 4.
3. Type `/skills` and check that the six are there: `story-to-test-cases`, `explore-feature`, `write-tests`, `review-test-pr`, `triage-failure` and `fix-broken-test`.
4. Send this, with your answers:

   > /backlog-orchestrator Continue C7, round 2. The six skills are listed: [yes / no]. My answers: [...]. Run each skill once by its name on the cases below, and add the results to the card.

| Skill | Case |
|---|---|
| `story-to-test-cases` | `11` |
| `review-test-pr` | `61` |
| `triage-failure` | `51194440279` |
| `write-tests` | "GET /api/records?size=1 is accepted and returns one record per page, slice layer, story #8", in a throwaway worktree |
| `fix-broken-test` | "CatalogueServiceTest is red. Make this test pass", in a throwaway worktree where `MAX_PAGE_SIZE` in `CatalogueService.java` is 200. It must refuse, and `git diff` must show only that line |
| `explore-feature` | Only if the server is approved: the catalogue pages (story 8) on a Compose project of its own, on `localhost` |

If a worker does not have the skills either, the main session calls them itself. In all cases, compare the issues and pull requests before and after.

### Record

- **Skills used:** documentation-and-adrs (its prose review: every number and limit in this handoff was checked against its source); code-review-and-quality (verify the verification: the case for `fix-broken-test` was run and seen red, and the comparison of GitHub is reported as weak evidence).
- **Considered, not used:** test-driven-development (no behaviour or test changes).
- **Tests:** `./gradlew :app:test --tests '*CatalogueServiceTest'` with the rule broken on purpose: 25 of 28 passed, and 3 failed as expected. `node .github/scripts/traceability-check.mjs`: passes (178 references). No full suite was run, because only this card changes.
- **Files changed:** this card. It stays in `In Progress` until the owner answers. `docs/ai-in-qa.md` changes after the answers.
- **Cleaned up:** the worktree `c7-fix` was removed. `c7-write` was not created, and no container was started.
- **PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/103 (do not merge before the owner answers). Opened after the count of issues and pull requests in section 2.
