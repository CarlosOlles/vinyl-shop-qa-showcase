# Task 41: Test strategy names JUnit 6

**Priority:** LOW

[tag:phase-1] [tag:docs] [tag:XS]

**Description:** Follow-up 2 from checkpoint C2. `docs/test-strategy.md` says "JUnit 5" in the unit, contract (Pact provider) and API E2E rows. The build actually uses JUnit 6 (`junit = "6.1.3"` in `gradle/libs.versions.toml`, JUnit Jupiter on the JUnit 6 BOM). Make the docs match the build. Artifact names that contain `junit5` (`pitest-junit5-plugin`, `au.com.dius.pact.provider:junit5`) are real coordinates and stay as they are.

**Acceptance criteria:**
- [x] `docs/test-strategy.md` names the JUnit version the build uses (JUnit 6 / JUnit Jupiter) wherever it now says JUnit 5.
- [x] Every other "JUnit 5" mention in docs, READMEs, ADRs and test headers is checked (`grep -rn "JUnit 5"`). Each one is either fixed or left on purpose with a reason in the handoff (e.g. an artifact name, or an ADR's historical context).
- [x] No code or build change.

**Verification:**
- [x] `grep -rn "JUnit 5"` output before and after is in the handoff.
- [x] `pr-gate` is green on the task PR.

**Dependencies:** 12

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`

**Estimated scope:** XS

---

## Handoff (round 1, backlog-worker)

**Summary:** `docs/test-strategy.md` now names JUnit 6 (Jupiter) in the Unit, Contract (Pact provider) and API E2E rows, matching `junit = "6.1.3"` / `junit-bom` in `gradle/libs.versions.toml`. The Pact provider cell notes that the pact-jvm artifact is still named `junit5`, so a reader who sees `au.com.dius.pact.provider:junit5` in the catalog is not confused. No code, build or config change.

**Files changed:** `docs/test-strategy.md`; this card (lane move + handoff).

**Tests:** docs-only change; no local build/test command applies. PR #30 (https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/30): CI run 49835653119 all 4 checks pass (actionlint, frontend-lint, build-and-smoke, pr-gate).

**Skills used:** none needed beyond the worker workflow (XS wording fix).

**Documentation changes:** this task is the documentation change; nothing else to document (no new commands or config).

### `grep -rn "JUnit 5"` before (excluding `.git`, `node_modules`, `.gradle`, `build`)

```
./.github/ISSUE_TEMPLATE/user-story.yml:61:        - label: Unit (JUnit 5, Mockito, AssertJ / Vitest)
./docs/test-strategy.md:16:| **Unit** | JUnit 5, Mockito, AssertJ; Vitest on the frontend | ...
./docs/test-strategy.md:19:| **Contract (frontend ↔ API)** | Pact JS + Vitest (consumer), `pact-jvm` with JUnit 5 (provider), ...
./docs/test-strategy.md:20:| **API E2E** | REST Assured + JUnit 5, responses validated against the OpenAPI schema | ...
./vinyl-shop-qa-showcase-plan.md:51:├── api-tests/                   # REST Assured + JUnit 5 against the running app
./vinyl-shop-qa-showcase-plan.md:113:| **Unit** | JUnit 5, Mockito, AssertJ | ...
./vinyl-shop-qa-showcase-plan.md:116:| **Contract (frontend ↔ API)** | ... provider with `pact-jvm` (JUnit 5) in `app/` ...
./vinyl-shop-qa-showcase-plan.md:117:| **API E2E** | REST Assured + JUnit 5, validation against the OpenAPI schema | ...
./tasks/board/Done/02, 09, 39, C2 (historical handoffs and checked boxes)
./tasks/board/TODO/17 (line 14), 22 (line 15), 29 (line 7)
./tasks/board/TODO/41 (this card's own text)
```

### After

```
./.github/ISSUE_TEMPLATE/user-story.yml:61:        - label: Unit (JUnit 5, Mockito, AssertJ / Vitest)
./vinyl-shop-qa-showcase-plan.md:51, 113, 116, 117 (unchanged)
./tasks/board/... (unchanged, as above)
```

No hits in `docs/adr/`, `app/README.md`, `api-tests/`, `README.md`, `CLAUDE.md` or any test header (Java/TS sources contain no "JUnit 5").

### Mentions left on purpose (not owned by this task; for the orchestrator/owner)

- `.github/ISSUE_TEMPLATE/user-story.yml:61` - user-facing issue template checkbox label; outside `docs/**`. Suggest the same wording, `Unit (JUnit 6 / Jupiter, Mockito, AssertJ / Vitest)`, in a follow-up or by the owner. Issues #8-#12 already created from it keep the old text (historical).
- `vinyl-shop-qa-showcase-plan.md:51, 113, 116, 117` - the binding project plan (project rules file, owner-controlled); written before Task 02 chose JUnit 6. Left as historical plan text; owner may update the wording.
- Task cards in `Done/` (02, 09, 39, C2) - historical records; must not be rewritten.
- TODO cards 17 (active task, do not touch), 22, 29 - other tasks' cards. The wording is harmless ("JUnit 5 + Mockito"); the implementing workers will use the catalog's JUnit 6. Card 29 refers to the pact-jvm provider, whose artifact really is `junit5`.
- Artifact coordinates `pitest-junit5-plugin` and `au.com.dius.pact.provider:junit5` in `gradle/libs.versions.toml` are real Maven coordinates and stay.

**Remaining issues:** none for this task.

---

## Review (round 1, reviewer): APPROVED

**Scope checked:** `git diff main...HEAD` touches only `docs/test-strategy.md` and this card. No code, build or config change.

**Correctness:**
- The three edited rows (Unit, Contract provider, API E2E) now say JUnit 6 (Jupiter), which matches `junit = "6.1.3"` and `junit-bom` / `junit-jupiter` in `gradle/libs.versions.toml`.
- The Pact provider cell's note that the artifact is still named `junit5` matches `au.com.dius.pact.provider:junit5` in the catalog. That note helps the reader.
- I re-ran `grep -rn "JUnit 5"` outside `tasks/board`. The only hits left are `.github/ISSUE_TEMPLATE/user-story.yml:61` and `vinyl-shop-qa-showcase-plan.md:51,113,116,117`. They match the handoff, and both files are outside `docs/**` (the issue template is a shared/CI-area file, and the plan belongs to the owner). The handoff gives a reason for leaving each one, so the acceptance criterion is met.
- No hits in `docs/adr/`, the READMEs or test headers.

**Findings:**
- FYI: the owner may want to align the issue template label and the plan wording in a small follow-up. That is not blocking.
- FYI: "pact-jvm on JUnit 6" describes the intended setup. Task 29 should confirm that the pact-jvm 4.7.x `junit5` provider module runs on the JUnit 6 Jupiter engine when it is wired up.

**Tests:** docs-only change, so no local build command applies. CI on the PR head is the gate: `pr-gate` must be green on the final head commit before merge.
