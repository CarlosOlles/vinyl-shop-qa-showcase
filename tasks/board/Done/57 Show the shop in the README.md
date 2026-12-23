## Review report (reviewer, round 2, 2026-12-23): APPROVED

Reviewed at `0d22b31`, the changes since round 1. No findings.

- **The three required points are fixed.** `docs/triage-guide.md` names the same options as the bug report form. The row for the hosted instance is gone from `app/README.md`, and "the four flags below" matches `JAVA_TOOL_OPTIONS` in the `Dockerfile`. Card 58 now has a search it can pass.
- **The two optional points are applied too:** "with Docker" in the README, and `app/src/main/java/**` in card 58.
- A new search for Render, Neon and production in the READMEs, `docs/` and `tasks/plan.md` finds only the origin of the 512 MB limit and matches that are not about hosting.
- The README's only change since round 1 is that wording, so its check on GitHub still holds.
- `node .github/scripts/traceability-check.mjs` passes, and nothing changed outside the owned paths. The suites are left to `pr-gate`, which must be green before the merge.

Skills: `documentation-and-adrs` (invoked in round 1, same review); preloaded `code-review-and-quality`.

## Review report (reviewer, round 1, 2026-12-23): CHANGES_REQUESTED

Reviewed at `b0a64dd`. The screenshots and the README are right. Three texts still need a fix, all of them in the owned paths.

**Required**

1. **`docs/triage-guide.md:96` still offers "production".** The table says it lists the fields of the bug report form, and gives "PR pipeline, nightly regression, manual testing or production" for "Where it was detected". This change removed that option from `.github/ISSUE_TEMPLATE/bug-report.yml`, so the guide now names a required value the form does not have. It also breaks the criterion that no document describes the deployment as existing. Fix: "PR pipeline, nightly regression or manual testing".
2. **`app/README.md:122` still plans for the hosted instance.** The `-XX:TieredStopAtLevel=1` row says "faster startup after the free instance wakes up from sleep [...] only if wake-up time turns out to be a problem". There is no such instance (D12). Fix: remove the row, or give a reason that is true for Compose and CI.
3. **Card 58 cannot pass its own verification.** It expects a search for "Render", "Neon" and "deploy" to find only the plan, the ADRs, the migrations, the board and GitHub Pages. But its first criterion asks comments to say when a value came from there, `app/README.md` keeps Render on purpose, and "deployable" (ADR 0003) and Compose's `deploy:` key also match. Fix: ask that every remaining match is history or unrelated to hosting, not that there are none.

**Optional**

- `README.md:10` says "with one Docker command", but the section it links to has two: `cp .env.example .env` and `docker compose up`. "With Docker" would be exact.
- Card 58, files likely touched: add `app/src/main/java/**` (`CatalogueService.java:51` names "the hosted database").

**Checked**

- The three images, opened one by one: each matches its alternative text. The records, prices and stock match `V3__seed_catalogue.sql` (66 records), and 24.90 + 32.00 + 29.00 = 85.90. That they came from the Compose stack is the handoff's statement; nothing in them contradicts it.
- The README on GitHub, on this branch: all the images load, the table is readable and the "Running it locally" anchor exists. Every relative link and image exists.
- Changed statements: `.env` is created from `.env.example` in CI, Compose and Testcontainers use the same `postgres:18.7-alpine`, and the 512 MB limit applies in Compose, which CI runs.
- D12 agrees with the owner's words and with `tasks/plan.md`. The ADRs are unchanged, except the template's decision range.
- `node .github/scripts/traceability-check.mjs` passes. No secrets, and nothing outside the owned paths.
- Not confirmed: `pr-gate` had not finished on `b0a64dd` when this was written. It must be green before the merge.
- Skill record: present, with evidence, and right for a documentation change.

Skills invoked: `documentation-and-adrs`; preloaded: `code-review-and-quality`.

---

# Task 57: Show the shop in the README

**Priority:** MEDIUM

[tag:docs] [tag:S]

**Description:** Owner decision (2026-12-23): the shop will not be deployed, so Phase 2 of the plan is dropped. The README shows the shop with screenshots taken from the Docker stack running locally, and the documents stop promising a deployment.

**Acceptance criteria:**
- [x] The README shows the catalogue, the search and the cart, with real data and alternative text that matches each image.
- [x] The screenshots come from the Compose stack, not from a mock-up.
- [x] The README says that the shop is not hosted and how to run it.
- [x] The decision is recorded in the plan as D12, and no document describes the deployment as existing or planned. The ADRs keep their text: they record what was known when they were written.

**Verification:**
- [x] Every relative link and image in the README exists.
- [x] `node .github/scripts/traceability-check.mjs` passes.
- [x] The README is readable on GitHub, seen in the branch of the pull request.

**Dependencies:** C6

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/shop-*.png`
- `vinyl-shop-qa-showcase-plan.md`, `tasks/plan.md`, `CLAUDE.md`, `app/README.md`, `docs/test-strategy.md`, `docs/ai-assisted-development.md`, `docs/adr/0000-template.md`, `.github/ISSUE_TEMPLATE/bug-report.yml`

**Estimated scope:** Small

---

## Handoff (orchestrator, round 1, 2026-12-23)

**Screenshots.** Taken with Playwright's Chromium from the Compose stack built from this branch (own project name and ports, removed afterwards with its volume). The catalogue at 1200 x 800, the other two at 900 x 680, with a scale of 1.5. The data is the seed of `V3__seed_catalogue.sql`.

**Texts.** Phase 2 is dropped in the plan (D12), its index, the test strategy, the bug report form and the READMEs. The hosting research of the plan stays, marked as not used.

**Left out on purpose.** Comments in the code, the `Dockerfile` and `docker-compose.yml` still name Render and Neon: Task 58. The migrations that name Neon cannot change, because Flyway checks that an applied script is the same.

**Skills used:** `using-agent-skills`; `documentation-and-adrs` (the decision goes where the project already keeps its own, D1 to D11, and the old ADRs are not rewritten).

## Handoff (orchestrator, round 2, 2026-12-23)

All five points of the review are applied.

1. `docs/triage-guide.md`: "production" is gone from the fields of the bug report form.
2. `app/README.md`: the row of `-XX:TieredStopAtLevel=1` is removed; the text above the table now says "the four flags", which are the ones the image sets.
3. Card 58: its search asks that every match left is history or not about hosting, and lists them.
4. Optional: `README.md` says "with Docker", and card 58 names `app/src/main/java/**`.

**Skills used:** `documentation-and-adrs`, as in round 1.
