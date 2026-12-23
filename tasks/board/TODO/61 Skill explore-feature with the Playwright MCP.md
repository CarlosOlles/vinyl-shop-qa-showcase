# Task 61: Skill explore-feature with the Playwright MCP

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:ui] [tag:M]

**Description:** The skill explores the running shop in a browser through the Playwright MCP, as a tester would, and suggests cases that are missing. It needs the MCP server configured for the project.

**Acceptance criteria:**
- [ ] `.mcp.json` declares the Playwright MCP with a fixed version, an isolated browser profile and its output in a folder Git ignores. `docs/ai-in-qa.md` says how to start it and that Claude Code asks each person to approve it.
- [ ] Given a feature and a running shop, the skill returns what it explored, what it saw with steps to reproduce, and the missing cases with the layer of each one. It checks `docs/traceability.md` before calling a case missing, and separates a possible bug from a missing test.
- [ ] It only explores a shop on `localhost`. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [ ] Run on at least two features (for example, filters and cart) against the Compose stack. The card has the findings, each one reproduced by hand or with a command before it is reported.
- [ ] The MCP's package, options and approval are checked against its official documentation.
- [ ] `pr-gate` is green.

**Dependencies:** 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.mcp.json` (new), `.gitignore`
- `.claude/skills/explore-feature/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** M

**Notes:**
- Only the owner approves an MCP server: never change a setting to approve it automatically. A session that was already open may not have the tools. If so, talk to the same pinned server from a throwaway script outside the repository and record that in the card; if that does not work either, finish the rest and stop with `NEEDS-OWNER` and the exact steps.
- The MCP's documentation recommends its CLI for coding agents. The plan asks for the MCP, so use it, and mention the alternative in `docs/ai-in-qa.md`.
- Follow "Local Docker safety" in the orchestrator settings: own project name and ports, and take down only that project.
- A confirmed bug becomes a new card and is not fixed here.
