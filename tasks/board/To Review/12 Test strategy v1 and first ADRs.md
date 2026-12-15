# Task 12: Test strategy v1 and first ADRs

**Priority:** HIGH

[tag:phase-0] [tag:docs] [tag:M]

**Description:** Write `docs/test-strategy.md` v1 and the first architecture decision records, so the reasoning behind the pyramid exists before the tests do and code comments have something to link to.

**Acceptance criteria:**
- [ ] `docs/test-strategy.md`: pyramid table, principles (lowest layer first, no duplication across layers without a reason), PR fast suite vs nightly full regression, contract testing approach (committed pacts, separate contract suite, drift check; D11), mutation testing section (placeholder until Task 33).
- [ ] `docs/adr/0000-template.md` plus ADRs: 0001 Testcontainers instead of H2, 0002 fast PR suite and full nightly regression, 0003 single deployable (Spring Boot serves the frontend), 0004 Pact in addition to OpenAPI checks, 0005 multi-page frontend instead of an SPA router (D10), 0006 Java 25 LTS instead of the latest non-LTS release (D7).
- [ ] All content in English, timeless language (describes the current state, not the history).

**Verification:**
- [ ] Manual check: every pyramid layer in the plan appears in the strategy; every ADR has context, decision, consequences.
- [ ] Markdown links resolve.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`
- `docs/adr/0000-template.md` … `docs/adr/0006-*.md`

**Estimated scope:** Medium
