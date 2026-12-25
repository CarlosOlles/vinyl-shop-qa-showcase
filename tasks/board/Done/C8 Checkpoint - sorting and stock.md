# Checkpoint C8: sorting and stock (after Tasks 80–84)

**Priority:** HIGH

[tag:phase-4] [tag:checkpoint] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms that sorting and stock control work together with everything of v1, before discounts change the total of the cart. The worker runs every check below and records the evidence in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself.

**Acceptance criteria:**
- [x] `./gradlew build`, every API test and every Playwright test pass on `main`, with no test skipped.
- [x] In the browser: each order with a search, filters and several pages; a sold out record; more copies than the stock.
- [x] A nightly on `main` with these changes is green, mutation and coverage included.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** 80, 81, 82, 83, 84

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

## Handoff (round 1, 2026-12-25): NEEDS-OWNER

Every check passes. Only the owner's sign-off is missing. Checked on `main` at `2a47976`, which has Tasks 80 to 84.

### 1. Every test, on this machine

| Command | Result |
|---|---|
| `./gradlew build` | Passed: 413 tests of the app, 17 contract, 8 of the specification comparison, 1 specification export |
| `npm --prefix frontend test` | 258 of 258 |
| `:api-tests:apiRegressionTest` | 42 of 42 |
| `npm --prefix e2e test` | 23 of 23 |

None failed and none was skipped. The API and browser tests ran against a stack of their own (project `c8`, removed).

### 2. In the browser

A script in Chromium, outside the test suites, compared the page with an order worked out from the whole catalogue:

- **Orders:** the default one and the five of "Sort by", with the search "a" and the format LP: 55 records on 3 pages. In all six, every record was in its place, and none was repeated or missing. "Sort by" showed the right order on the last page.
- **Sold out:** the page of "Head Hunters" says "Sold out" and has no button to add it.
- **More copies than the stock:** "Blue Train" has 1 copy. The second add and a quantity of 2 in the cart were refused with `Only 1 copy of "Blue Train" is in stock.`, and the cart stayed at 1.
- The console showed only the two 409 answers of those refusals.

### 3. Nightly

Started for this checkpoint with `gh workflow run nightly.yml --ref main`: [51776331573](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51776331573), on `2a47976`. All 9 jobs passed. The report was published and the log says "Posted to Slack."

| Layer | Run | Passed | Failed | Flaky | Skipped |
|---|---:|---:|---:|---:|---:|
| Unit (frontend) | 258 | 258 | 0 | 0 | 0 |
| Unit (backend) | 155 | 155 | 0 | 0 | 0 |
| Integration | 266 | 266 | 0 | 0 | 0 |
| Contract | 35 | 35 | 0 | 0 | 0 |
| API E2E | 42 | 42 | 0 | 0 | 0 |
| UI E2E | 23 | 23 | 0 | 0 | 0 |

- **Mutation:** 79 of 85 killed (93%; the limit is 80%).
- **Coverage:** backend 98.1% of lines and 89.4% of branches (limits 80% and 70%); frontend 97.6% of lines (limit 80%).
- It is also the first run on Linux of the browser tests of Tasks 82, 84, 98 and 99.

### 4. Known limits, none blocking

- If the shopper leaves the page before a refusal arrives, the next page shows the real cart but not the reason (Task 84).
- At 320 pixels with the text at 200%, the closed "Sort by" cuts the end of the longest options (Task 82).
- Two screenshots of the README are older than these changes. Task 96 updates them.
- The bug planned in Task 92 would probably be caught on the pull request and not by the nightly, because `RecordSortTest` runs on every pull request. Another bug has to be chosen there; the tests stay.

### Question for the owner

Do you sign off C8, so that the discount codes (Tasks 85 to 87) can start?

## Sign-off

The owner, Carlos, signed off C8 on 2026-12-25, in chat: "aprobamos" (we approve). No follow-up tasks. The owner also asked not to start new implementations in that session, so Task 85 waits for another one.
