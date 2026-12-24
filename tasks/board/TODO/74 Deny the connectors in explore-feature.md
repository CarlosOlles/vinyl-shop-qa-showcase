# Task 74: Deny the connectors in explore-feature

**Priority:** LOW

[tag:phase-3] [tag:skills] [tag:security] [tag:XS]

**Description:** Found at C7 and accepted by the owner on 2026-12-24. `explore-feature` needs the Playwright MCP, so it cannot deny `mcp__*` and lists the other servers by name. The connectors of claude.ai can have an identifier as their name, for example `mcp__294273d0-a813-442b-a011-24e45a0eb0f4__send_message` (Gmail), and no pattern of the skill matches it. The skill could then use connectors that send or publish something, and a GitHub connector with such a name would not be denied either.

**Acceptance criteria:**
- [ ] The frontmatter of `explore-feature` denies the servers whose name is an identifier, and the other servers seen at C7 that no pattern matches, such as `mcp__claude-artifacts__*`.
- [ ] The tools of `mcp__playwright__` that the skill uses are still allowed.
- [ ] `docs/ai-in-qa.md` says what is denied and which servers can still get through.

**Verification:**
- [ ] The trial of "Check the limits" in `docs/ai-in-qa.md`, with fake MCP servers: one named with an identifier is denied, and one named `playwright` runs. Nothing real is called.
- [ ] `pr-gate` is green.

**Dependencies:** 61

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/explore-feature/SKILL.md` (frontmatter)
- `docs/ai-in-qa.md` (section `explore-feature`)

**Estimated scope:** XS

**Notes:**
- A pattern for the shape of an identifier, such as `mcp__*-*-*-*-*__*`, may be enough. Try it before relying on it, because the documentation does not say how these patterns work (ADR 0009).
- The other five skills deny `mcp__*` and need no change.
- Only the owner approves the real Playwright server. This task does not need it.
