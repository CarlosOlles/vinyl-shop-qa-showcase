# Checkpoint C9: v2 feature complete (after Tasks 85–87)

**Priority:** HIGH

[tag:phase-4] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. The simulated bugs only prove something if everything was green before them, so v2 has to be finished and correct first. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [x] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [x] In the browser: a percentage code, a fixed code, an expired code, and a code with sorting, filters and the stock limit in the same visit.
- [x] The last two nightlies on `main` are green, and the three stories have a test for every scenario in `docs/traceability.md`.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C8, 85, 86, 87

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

## Handoff (round 1, 2026-12-25): NEEDS-OWNER

Every test and every browser check passes on `main` at `cfa59fa`, which has Tasks 85, 86, 87 and 102. **One point is open:** the last two nightlies are green, but both ran before the discount codes were merged. Their box stays empty until the owner decides.

### 1. Every test, on this machine

| Command | Result |
|---|---|
| `./gradlew build --rerun-tasks` | Passed: 519 tests of the app, 21 contract, 8 of the specification comparison, 1 specification export, 298 frontend |
| `./gradlew contractTest` | Passed; `frontend/pacts/` did not change |
| `:api-tests:apiRegressionTest` | 44 of 44 |
| `npm --prefix e2e test` | 24 of 24 |

None failed and none was skipped. The API and browser tests ran against a stack of their own (project `c9`). The pipeline of `main` is also green on this commit: [51798712334](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51798712334).

### 2. In the browser

A script in Chromium, outside the test suites, with the expected amounts worked out apart from the shop:

- **Percentage:** `vinyl10` with spaces takes €2.49 off €24.90. `VINYL15` replaces it and takes €3.74 (3.735, rounded to the even cent). It is still there after a reload.
- **Fixed:** `WELCOME5` takes €5.00 off one copy and off two, and can be removed. `GIFT20` on a record of €9.90 gives a total of €0.00.
- **Expired:** `SUMMER10` is refused with `Discount code SUMMER10 has expired.`, and the cart keeps `VINYL10` and its total. The same happens with an unknown code and an empty one.
- **Expires inside the cart** (last day changed in the database of that stack): the code stays, with a message that it has expired, and takes €0.00 off. Another code replaces it.
- **All in one visit:** search "a", Jazz, LP, by price: 22 records on 2 pages, each in its place. A second copy of "Blue Train" (1 in stock) was refused on its page and in the cart, and the discount of €4.48 did not change. Then the order from high to low, a second record from there, and the discount followed the new subtotal: €9.28 of €61.90.
- There were no page errors. The console showed only the five refusals (400, 404 and 409) that the script asked for.

The first run of the script failed in three visits, because of the script: it looked for "Blue Train" on the wrong page, and it left the catalogue while the page still said "Adding…". I also checked that second case: the browser asks before leaving, as designed, and the record is saved if the shopper stays.

### 3. Nightlies

| Run | Started | Commit | Result | Has the discount codes? |
|---|---|---|---|---|
| [51776331573](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51776331573) | by hand, 25 December, 11:15 UTC | `2a47976` | 9 of 9 jobs green | No: 5 commits older |
| [51748726482](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51748726482) | on schedule, 25 December, 07:37 UTC | `2d215f5` | 9 of 9 jobs green | No: 19 commits older, also without sorting and stock |

What only the nightly checks was run here on `cfa59fa`:

- **Mutation:** 109 of 115 killed (95%; the limit is 80%).
- **Coverage:** backend 98.4% of lines and 91.2% of branches (limits 80% and 70%); frontend 97.9% of lines (limit 80%).
- **Not proved:** the full API and browser suites on Linux with the discount codes. The pipeline of `main` runs only their smoke tests.

### 4. Traceability

The scenarios of the three issues and those of `docs/traceability.md` are the same: 10 in #131, 9 in #132 and 10 in #133. Each one names at least one test. `traceability-check.mjs` passes: every test named there exists, and the suites above ran with none skipped.

### 5. Found, none blocking

- **Proposed task (LOW):** the limit of 50 characters of Task 102 has tests, but neither issue #133 nor `docs/traceability.md` names it.
- Issue #133 is still open. Closing it needs the owner's yes.

### 6. Left on this machine

The stack `c9` is still running (ports 18090 and 15490). The permission check of the session blocked the command that removed it, so it was not tried again. To remove only that stack and its image, from the root of the repository:

```
docker compose -p c9 down -v
docker image rm vinyl-shop-app:c9
```

### Skills used

- `playwright-best-practices`: locators by role and assertions that wait, in the browser script.
- `browser-testing-with-devtools`: console, network answers and screenshots checked in every visit, in a browser profile of its own. The script used Playwright and not the DevTools server.
- Not used: `test-driven-development`, because no code or test changed.

**Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/146

**Files:** this card, and the missing line of Task 102 in `tasks/plan.md`. No other document changes, because the shop did not change.

### Questions for the owner

1. **Nightly.** How do we close the third criterion?
   - **A (recommended):** start one now with `gh workflow run nightly.yml --ref main`. It takes a few minutes, posts to Slack and publishes the report on Pages. If it is green, the last two nightlies are green and the newest one has all of v2.
   - **B:** wait for the scheduled one of 26 December. It costs nothing, but Tasks 89 to 91 wait too.
   - **C:** accept the two old ones with the local results above. The full suites would then not have run on Linux with the discount codes before the first simulated bug.
2. **Sign-off.** With that settled, do you sign off C9, so that the simulated bugs (Tasks 89 to 91) can start?
3. **Issue #133.** May it be closed?

## Sign-off

The owner, Carlos, signed off C9 on 2026-12-25, in chat ("yes!"), on the condition that a new nightly was green. The answers to the questions above:

1. **Nightly:** option A. [51801381014](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51801381014), started by hand on `cfa59fa`, is green in its 9 jobs. So the last two nightlies on `main` are green, and the newest one has all of v2.
2. **Sign-off:** yes. Tasks 89 to 91 can start.
3. **Issue #133:** closed.

The stack `c9` and its image were removed, also with the owner's yes. The LOW task proposed in section 5 has no card yet.
