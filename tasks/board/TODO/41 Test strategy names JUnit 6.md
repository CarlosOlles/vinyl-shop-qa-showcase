# Task 41: Test strategy names JUnit 6

**Priority:** LOW

[tag:phase-1] [tag:docs] [tag:XS]

**Description:** Follow-up 2 from checkpoint C2. `docs/test-strategy.md` says "JUnit 5" in the unit, contract (Pact provider) and API E2E rows. The build actually uses JUnit 6 (`junit = "6.1.3"` in `gradle/libs.versions.toml`, JUnit Jupiter on the JUnit 6 BOM). Make the docs match the build. Artifact names that contain `junit5` (`pitest-junit5-plugin`, `au.com.dius.pact.provider:junit5`) are real coordinates and stay as they are.

**Acceptance criteria:**
- [ ] `docs/test-strategy.md` names the JUnit version the build uses (JUnit 6 / JUnit Jupiter) wherever it now says JUnit 5.
- [ ] Every other "JUnit 5" mention in docs, READMEs, ADRs and test headers is checked (`grep -rn "JUnit 5"`). Each one is either fixed or left on purpose with a reason in the handoff (e.g. an artifact name, or an ADR's historical context).
- [ ] No code or build change.

**Verification:**
- [ ] `grep -rn "JUnit 5"` output before and after is in the handoff.
- [ ] `pr-gate` is green on the task PR.

**Dependencies:** 12

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`

**Estimated scope:** XS
