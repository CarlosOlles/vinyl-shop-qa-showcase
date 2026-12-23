# Task 63: Show the live shop in the documents

**Priority:** LOW

[tag:phase-2] [tag:docs] [tag:S]

**Description:** The README still says that deployment is to come. Someone who opens the repository should reach the running shop in one click and know why the first page can take a minute.

**Acceptance criteria:**
- [ ] The README links to the live shop and its API documentation near the top, warns about the first visit after a sleep, and shows `deploy.yml` next to the other two pipelines.
- [ ] The status line of the README, `docs/test-strategy.md` and the project plan describe the deployment as it is.
- [ ] `docs/ai-assisted-development.md` is right about the skills used in this phase.

**Verification:**
- [ ] Every new link works.
- [ ] `node .github/scripts/traceability-check.mjs` passes.

**Dependencies:** 60, 61, 62

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/**` if a diagram changes
- `docs/test-strategy.md`, `docs/ai-assisted-development.md`

**Estimated scope:** Small
