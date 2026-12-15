# Task 12: Test strategy v1 and first ADRs

**Priority:** HIGH

[tag:phase-0] [tag:docs] [tag:M]

**Description:** Write `docs/test-strategy.md` v1 and the first architecture decision records, so the reasoning behind the pyramid exists before the tests do and code comments have something to link to.

**Acceptance criteria:**
- [x] `docs/test-strategy.md`: pyramid table, principles (lowest layer first, no duplication across layers without a reason), PR fast suite vs nightly full regression, contract testing approach (committed pacts, separate contract suite, drift check; D11), mutation testing section (placeholder until Task 33).
- [x] `docs/adr/0000-template.md` plus ADRs: 0001 Testcontainers instead of H2, 0002 fast PR suite and full nightly regression, 0003 single deployable (Spring Boot serves the frontend), 0004 Pact in addition to OpenAPI checks, 0005 multi-page frontend instead of an SPA router (D10), 0006 Java 25 LTS instead of the latest non-LTS release (D7).
- [x] All content in English, timeless language (describes the current state, not the history).

**Verification:**
- [x] Manual check: every pyramid layer in the plan appears in the strategy; every ADR has context, decision, consequences.
- [x] Markdown links resolve.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`
- `docs/adr/0000-template.md` … `docs/adr/0006-*.md`

**Estimated scope:** Medium

## Handoff (round 1)

**Summary:** Wrote `docs/test-strategy.md` v1 (goals, pyramid table with all seven layers from plan section 4, eight principles, PR fast suite vs nightly full regression vs post-deploy smoke, contract testing with committed pacts / separate suite / drift check / OpenAPI baseline per D6 and D11, mutation testing placeholder for Task 33 with the already-fixed scope). Added `docs/adr/0000-template.md`, ADRs 0001–0006 as listed in the acceptance criteria (each with Status, Date, Related, Context, Decision, Alternatives considered, Consequences) and an index `docs/adr/README.md`.

**Files changed:**
- `docs/test-strategy.md` (new)
- `docs/adr/README.md` (new, index)
- `docs/adr/0000-template.md` (new)
- `docs/adr/0001-testcontainers-instead-of-h2.md` … `docs/adr/0006-java-25-lts.md` (new)
- this card (moved and handoff)

**Tests and checks:** No build/test command exists yet (CLAUDE.md Commands is empty). Verification steps run:
- Manual check: all seven pyramid layers of plan section 4 (Unit, Integration slices, Service integration, Contract, API E2E, UI E2E, Test quality) appear in the strategy table; every ADR has Context, Decision and Consequences.
- Markdown links: a shell script resolved every relative link in `docs/test-strategy.md` and `docs/adr/*.md` (0 broken; the template's `NNNN` placeholder is skipped on purpose); the two anchors (`#pr-fast-suite-and-nightly-full-regression`, `#contract-testing`) match GitHub heading slugs.
- Grep for history wording (`will`, `previously`, `for now`, ...) to keep the language timeless.

**Skills used:** documentation-and-adrs.

**Decisions:**
- ADR heading set: Status/Date/Related bullets plus Context, Decision, Alternatives considered, Consequences (no prior convention existed). Files named `NNNN-kebab-title.md`.
- Added `docs/adr/README.md` as an index (inside the owned `docs/adr/**`).
- ADR dates: 0004 uses 2026-12-14 (D6 date); the others 2026-12-15.
- Strategy references files that later tasks create (`docs/traceability.md`, `docs/triage-guide.md`, `docs/bug-log.md`, `docs/openapi.yaml`, `CONSTRAINTS.md`) in code formatting, not as links, so no link is broken today.

**Documentation changes:** this task is documentation. Not touched (not owned): `README.md` and `CLAUDE.md` could link to `docs/test-strategy.md` and `docs/adr/`; suggested for the orchestrator or a later task (e.g. the final README task).

**Remaining issues:** Mutation testing section is a placeholder until Task 33 (by design).

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/3 (branch `docs/12-test-strategy-adrs`, 3 commits, squash on merge). Note: the first commit only contains the card rename because a pathspec error aborted the first `git add`; the second commit carries the content.

## Review (round 1): APPROVED

**Scope reviewed:** `docs/test-strategy.md`, `docs/adr/README.md`, `docs/adr/0000-template.md`, ADRs 0001–0006, this card; PR #3 diff (only owned paths changed).

**Acceptance criteria**
- Strategy: pyramid table with all seven layers of plan section 4 (Unit, Integration slices, Service integration, Contract, API E2E, UI E2E, Test quality), the five plan principles plus three project rules (lowest layer first, no duplication without a reason, independence, never skip a real-bug test, flaky handling, no fixed waits, self-documenting tests), PR fast suite vs nightly vs post-deploy smoke (matches plan section 5), contract testing with committed pacts, separate suite and drift check (D11) plus the OpenAPI baseline (D6), mutation testing placeholder for Task 33 with the scope fixed in plan section 4. Met.
- ADRs 0000–0006 exist with the required titles; each has Context, Decision, Alternatives considered and Consequences. Met.
- English, timeless language: no history wording found (the Task 33 placeholder is required by the AC). Met.

**Consistency with D1–D11 and tasks/plan.md:** ADR 0001 (Testcontainers/`unaccent`), 0002 (fast PR / nightly), 0003 (single deployable, D1), 0004 (Pact + openapi-diff, D6/D11, dated 2026-12-14 like D6), 0005 (multi-page, D10), 0006 (Java 25 LTS, D7) match the plan text. ADR numbers match every reference in `tasks/plan.md` and the cards for Tasks 05, 07, 20 and C2.

**Verification run by the reviewer**
- Relative-link check over `docs/test-strategy.md` and `docs/adr/*.md`: 0 broken (template placeholder skipped). Anchors `#pr-fast-suite-and-nightly-full-regression` and `#contract-testing` match their headings.
- No build/test command exists yet (CLAUDE.md Commands is empty); nothing to run.

**Non-blocking notes (for a later revision)**
1. ADR 0003 Context: "Free plans offer one small web service" oversimplifies Render's free tier (750 instance hours a month shared across services, plus free static sites). Suggested: "750 instance hours a month, enough for one always-on service".
2. Strategy, Mutation testing "Scope": the sentence joins two different reasons with "so" ("so the run stays fast enough for the nightly and services have Mockito unit tests…"). Mockito unit tests for services are a consequence of only unit tests running against mutants, not part of keeping the run fast; split into two sentences.
3. Strategy pyramid "Where it lives" for the contract provider says `app/src/test`; if Task 29 uses a separate `contractTest` source set, update the path then.
4. README.md/CLAUDE.md links to the strategy and ADRs are outside this task's owned paths, so they were not added; left to a later task.
