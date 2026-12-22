# Checkpoint C4: v1 feature complete (after Tasks 21–27)

**Priority:** HIGH

[tag:checkpoint] [tag:phase-1] [tag:human] [tag:XS]

**Description:** Verification gate. Confirms the v1 shop works end to end before the contract and E2E layers are written against it. The worker runs every check below and records the evidence (commands, output summaries, screenshots where useful) in this card, then stops with a `NEEDS-OWNER` question asking for sign-off. It never signs off itself. The reviewer lands the card only after the owner's answer is recorded here. Tasks 28, 30, 31 and 33 depend on it.

**Acceptance criteria:**
- [x] Backend and frontend tests pass.
- [x] In the browser: search, filter, detail, cart (add, change quantity, remove, total, reload, moving between pages) all work.
- [x] OpenAPI baseline committed and the breaking-change check passes.
- [x] Owner sign-off recorded in this card (name, date and any follow-up tasks).

**Verification:**
- [x] Evidence for every check above is in the card and was produced in this run, not copied from earlier handoffs.

**Dependencies:** C3, 21, 22, 23, 24, 25, 26, 27

**Parent:** None

**Children:** None

**Files likely touched:**
- This card only (a gap found here becomes a new task, not a fix inside the checkpoint)

**Estimated scope:** XS

---

## Handoff (worker, round 1, 2026-12-22)

**Status:** superseded by round 2 below. This round found one defect: after the browser's Back button, the cart page could show an old quantity and total, so the browser criterion was left unticked.

Everything below was run on branch `chore/C4-v1-feature-complete` at `8b621b5` (the tip of `main`), on Windows 11, Temurin 25.0.5.1, Docker engine 29.10.2.

### 1. Backend and frontend tests: pass

`./gradlew build --rerun-tasks` (nothing reused): **BUILD SUCCESSFUL in 1m 9s**, 16 tasks executed. Counts from `app/build/test-results/`:

| Task | Tests | Failed, errors or skipped |
|---|---|---|
| `:app:test` | 320 in 24 classes | 0 |
| `:app:openApiDiff` | 8 | 0 |
| `:app:openApiExport` | 1 | 0 |
| `:app:frontendTest` (Vitest) | 136 in 11 files | 0 |

`./gradlew :api-tests:apiRegressionTest` against the Compose stack: 5 of 5 passed (`HealthSmokeTest` 1, `FrontendPagesSmokeTest` 4). The module has no catalogue or cart tests yet; that is Task 30.

### 2. OpenAPI baseline: committed, check passes

- `docs/openapi.yaml` is tracked in Git. `:app:openApiCheck` ran and passed inside the build above; the exported spec is byte-identical to the baseline (`cmp`).
- It covers the list, detail and facets endpoints and the five cart operations.
- That the check fails on a breaking change was not tried again by editing the API here. The 8 `openApiDiff` tests, which cover the comparison, ran in this build.

### 3. Browser, against the Compose stack

Stack: `JAR_SOURCE=prebuilt docker compose up --build -d --wait` with the jar from step 1. There was no `vinyl-shop_postgres-data` volume before, so the database was new (66 seed records). Both containers became healthy. Browser: the desktop app's built-in one, about 1024 px wide, with simulated mouse and keyboard input. Reloads used `location.reload()` and Back used the browser tool's history command.

| Check | Steps | Result |
|---|---|---|
| Search | `camaron` + Enter | 2 records, both by Camarón de la Isla |
| Search, no match | `zzzznotfound` | "No records match your search and filters." |
| Empty search | clear the box + Enter | `/`, 66 records |
| Filter resets the page | from `?page=2` choose Rock, Apply | `/?style=Rock`, 20 records, all Rock, page 1 |
| Filters combined | 1950 to 1965, Columbia, Jazz, LP | 3 records, all matching (Kind of Blue, Mingus Ah Um, Time Out) |
| Filter + pagination | from 1960, Next page | `/?yearFrom=1960&page=2`, page 2 of 3, no year before 1960; same after a reload |
| Search + filters, reload | `?q=miles&style=Jazz&format=LP` | same 4 records, controls still filled in |
| Reversed years | 1990 to 1965 | message shown, both fields marked, focus on the first, no navigation |
| Clear | "Clear search and filters" | `/`, 66 records |
| **Back keeps the filters** | from the combined filters choose Blue Note, Soul, EP, Apply, then Back | address, results and all controls show the earlier filters; Apply again keeps them. Navigation type `back_forward`, so the page was reloaded (the case that failed in Task 26) |
| Detail | click Bitches Brew | all fields match `GET /api/records/4`; the page title names the record |
| Detail, reload / unknown id | `?id=43` / `?id=999999` | same record / "Record not found" with a link back |
| Cart: add | Kind of Blue from the catalogue, Bitches Brew twice from its page | header 1, then 3; cart lines 1 and 2, total €88.90 |
| Cart: change quantity | Bitches Brew 3 → 5 | line €160.00, total €209.80, header 7 |
| Cart: invalid quantity | 0 | message under the field, cart unchanged |
| Cart: reload | reload the cart page | same lines, total and header |
| Cart: moving by links and addresses | cart → catalogue → a record → cart | header 7 on each page, same cart |
| Cart: remove | Kind of Blue, then Bitches Brew | total €160.00, header 5; then "Your cart is empty.", header 0, also after a reload |
| **Cart: moving with Back** | see section 4 | **Fails: old count, lines and total** |

After the adds, the quantity change and the first removal, the totals shown matched `GET /api/carts/{id}` or the sum of the lines. The console was empty at each of the three points where it was read (cart, detail, catalogue), and the app log has no errors.

**Not checked:** narrow widths, a screen reader, other browsers, and a page restored from the back/forward cache.

### 4. Defect found: Back can show an old cart and total

**Steps** (reproduced once on the cart page; the header count alone was wrong in two more runs on the catalogue):
1. Cart with 1 × Kind of Blue and 3 × Bitches Brew: total €120.90, "Cart (4)".
2. Click Kind of Blue, then "Add to cart". The header says "Cart (5)".
3. Go back.

**Result:** the cart page shows quantity 1, total €120.90 and "Cart (4)". The API has quantity 2 and €145.80. A reload shows the right cart. The saved cart is never wrong, only what is shown.

**Cause:** the API answers `GET /api/carts/{id}` with no `Cache-Control` header, and the client does not ask for a fresh answer. When Back reloads a page, the browser may reuse stored answers; on the catalogue, the timing entry for the cart request reported delivery from `cache` with 0 bytes transferred. The existing `pageshow` handlers only cover pages restored from the back/forward cache. Task 27's checks did include Back, but this case was not caught there.

**Who sees it:** anyone whose browser reloads the page on Back instead of restoring it from memory. How often that happens in a normal Chrome, Firefox or Safari was not measured.

**Proposed new task (45, HIGH, XS): "Cart is never served from the browser cache"**
- Send `Cache-Control: no-store` on every `/api/carts` response, with a controller test written first. This is the lowest layer that can hold the rule. (Alternative: `cache: 'no-store'` on the client's cart request.) Neither fix has been tried.
- Repeat the steps above in the browser, for the cart page and for the header on the catalogue.
- Check whether the header should appear in the OpenAPI baseline and in `docs/api-conventions.md`.
- Add "Back after a cart change shows the current cart" to Task 32's cases.

### Owner question (round 1, answered below)

Do you sign off C4? Please give your name and the date for the card.

- **A. Fix first (recommended).** Create Task 45, land it, repeat the Back check here, then sign off. Tasks 28, 30, 31 and 33 wait for a very small task. The card asks for "total" and "moving between pages" to work, and a wrong total on the cart page is a visible fault in a shop.
- **B. Sign off now, with Task 45 as a follow-up.** Tasks 28, 30, 31 and 33 can start at once. The fault stays in `main` until Task 45 lands, and Tasks 28 and 30 may need a small update if the new header becomes part of the contract.

### Skills used

- git-workflow-and-versioning: task branch, a card-only commit, PR against `main`.
- anthropic-skills:built-in-browser: all the browser checks in sections 3 and 4.
- browser-testing-with-devtools: console, network and timing data read next to the page; page scripts only read state or reloaded the page.
- frontend-ui-engineering: its list of states (empty, error, invalid input) added the no-match, unknown record, invalid quantity and empty cart checks.
- debugging-and-error-recovery: the wrong header count was reproduced, reduced to the cached cart request, and then checked on the cart page. No fix, because a checkpoint does not change code.

Considered and not invoked: test-driven-development (no behaviour changed).

**Files changed:** this card only. It stays in `In Progress` until the owner answers. **Documentation:** none needed, nothing changed in the product.

**Local state:** the stack was stopped with `docker compose down`. The volume `vinyl-shop_postgres-data`, created by this run, is kept and holds one empty cart.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/54 (do not merge before the owner answers).

## Owner answer (2026-12-22)

Question: the round 1 question above (A: fix the defect first, or B: sign off with the fix as a follow-up).

Answer, from the owner Carlos Ollés in chat on 2026-12-22: "fix the bug first" (option A). This is not a sign-off.

Task 45 fixed it and is merged as `572dd28` (PR #55).

## Handoff (worker, round 2, 2026-12-22)

**Status:** the defect no longer occurs and every check on the card passes. Signed off by the owner on 2026-12-22 (see the end of the card).

Everything below was run again on this branch at `6ac9d0b`, which is `main` at `572dd28` plus this card, on the same machine and tool versions as round 1.

### 1. Tests and OpenAPI baseline: pass

- `./gradlew build --rerun-tasks`: **BUILD SUCCESSFUL in 1m 6s**, 16 tasks executed. `:app:test` 334, `:app:openApiDiff` 8, `:app:openApiExport` 1, `:app:frontendTest` 136; none failed or skipped.
- `:app:openApiCheck` ran and passed in that build. The exported spec is byte-identical to `docs/openapi.yaml`.
- `./gradlew :api-tests:apiRegressionTest` against the Compose stack: 5 of 5.

### 2. The defect from round 1: fixed

Stack: `JAR_SOURCE=prebuilt docker compose up --build -d --wait` with the jar from step 1. `POST /api/carts` answers with `Cache-Control: no-store`. In each case below the navigation type was `back_forward`, so Back reloaded the page.

| Page | Steps | Round 1 | Now |
|---|---|---|---|
| Cart | 1 × Kind of Blue and 3 × Bitches Brew (€120.90); open Kind of Blue, add it, Back | quantity 1, €120.90, "Cart (4)" | quantity 2, €145.80, "Cart (5)"; the database has the same quantities |
| Catalogue header | header at 9; open Bitches Brew, add 3 copies, Back | old count | "Cart (12)", correct |
| Cart, after a removal | remove Kind of Blue, open the catalogue, Back | not tried | only Bitches Brew, €96.00, "Cart (3)" |

In the first two cases the timing entry for the cart request shows data transferred from the server, not the browser cache.

### 3. The other browser flows, repeated: pass

| Check | Result |
|---|---|
| Search `camaron`; no match; empty search | 2 records by Camarón de la Isla; "No records match your search and filters."; 66 records |
| Rock from `?page=2` | page reset, 20 records, all Rock |
| 1950 to 1965, Columbia, Jazz, LP | the same 3 records as in round 1 |
| Back after changing label, style and format | earlier filters in the address, results and controls; Apply again keeps them |
| From 1960, Next page, reload | page 2 of 3, no year before 1960 |
| Search with filters, reload | 4 records, controls still filled in |
| 1990 to 1965; Clear | message, both fields marked, no navigation; 66 records |
| Detail of record 43 after a reload; unknown id | all fields match the API; "Record not found" |
| Cart: add from the catalogue and from the record page | header and lines correct |
| Cart: change both quantities; invalid quantity 0 | €120.90, header 4; message, total unchanged |
| Cart: reload; moving to the catalogue and back | same lines, total and header |
| Cart: remove one, then the last | €96.00, header 3; then "Your cart is empty.", header 0, also after a reload |

The console was empty at each of the three points where it was read (cart, catalogue, detail). The app log has no errors.

**Not checked, as in round 1:** narrow widths, a screen reader, other browsers, and a page restored from the back/forward cache. No automated test covers Back in a browser yet: Task 32 lists that case.

### Owner question (round 2, answered below)

Do you sign off C4 (v1 feature complete)? Please give your name and the date for the card, and any follow-up tasks you want.

**Recommendation:** sign off, with no new tasks. Tasks 28, 30, 31 and 33 can then start.

### Skills used in round 2

No skill was invoked again. The workflows invoked in round 1, in the same session, were followed: git-workflow-and-versioning (merge of `main`, no force-push), anthropic-skills:built-in-browser and browser-testing-with-devtools (sections 2 and 3), debugging-and-error-recovery (the same steps repeated after the fix).

**Files changed by this task:** this card only. **Documentation:** none needed.

**Local state:** the stack was stopped with `docker compose down`; the database volume is kept.

## Owner sign-off (2026-12-22)

Question: the round 2 question above (sign-off, name, date and follow-up tasks).

Answer, from the owner Carlos Ollés in chat on 2026-12-22: "I sign off C4. add those cases to T30 and continue the implementation".

1. **Sign-off:** C4 signed off by the owner, Carlos Ollés, on 2026-12-22.
2. **Follow-up tasks:** no new task. "Those cases" are three API cases for the existing Task 30: a walk through search, filters and pagination together; the rest of the cart lifecycle; and two independent carts. The orchestrator adds them to card 30 in Task 30's own branch, so this branch does not change that card.

The card moves to `To Review`. The round 2 evidence was not run again.


## Review report (reviewer, round 2, 2026-12-22)

**Verdict: APPROVED.** No blocking findings. Reviewed at `a3ded0d` (clean checkout, equal to the PR head, up to date with `main` at `572dd28`).

**Checked by the reviewer**
- Sign-off: the card quotes the owner's chat messages word for word, both "fix the bug first" and "I sign off C4. add those cases to T30 and continue the implementation", with name and date.
- Scope: the branch differs from `main` only in this card. Card 30 is untouched.
- Dependencies: C3, 21 to 27 and 45 are all in `Done`.
- `./gradlew build --rerun-tasks`: BUILD SUCCESSFUL, 16 tasks executed. `:app:test` 334, `:app:openApiDiff` 8, `:app:openApiExport` 1, `:app:frontendTest` 136; 0 failed, errors or skipped. The counts equal those in the card. `:app:openApiCheck` ran in this build.
- The round 1 defect: `CartNoStoreFilter` and its `CartControllerTest` assertion are on this branch, and card 32 lists the Back case, as the card says.
- Every acceptance and verification box has evidence in the card, produced on this product code.

**Not repeated by the reviewer:** the browser flows and `apiRegressionTest` against the Compose stack. For those this review relies on the worker's recorded evidence.

**Findings**
- FYI: the owner's words say "those cases" without listing them. The three cases named in the card are the worker's record of that conversation; the review of Task 30 should check that they reached card 30.

**Skill record:** present, with evidence for each skill; round 2 states openly that none was invoked again. No behaviour changed, so test-driven-development is not required. Documentation: none needed.

**Skills invoked by the reviewer:** code-review-and-quality, git-workflow-and-versioning.
