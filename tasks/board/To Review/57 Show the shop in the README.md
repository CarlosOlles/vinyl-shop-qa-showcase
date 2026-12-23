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
- [ ] The README is readable on GitHub, seen in the branch of the pull request.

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
