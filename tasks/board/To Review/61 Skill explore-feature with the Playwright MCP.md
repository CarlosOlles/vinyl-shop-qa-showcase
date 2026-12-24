# Task 61: Skill explore-feature with the Playwright MCP

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:ui] [tag:M]

**Description:** The skill explores the running shop in a browser through the Playwright MCP, as a tester would, and suggests cases that are missing. It needs the MCP server configured for the project.

**Acceptance criteria:**
- [x] `.mcp.json` declares the Playwright MCP with a fixed version, an isolated browser profile and its output in a folder Git ignores. `docs/ai-in-qa.md` says how to start it and that Claude Code asks each person to approve it.
- [x] Given a feature and a running shop, the skill returns what it explored, what it saw with steps to reproduce, and the missing cases with the layer of each one. It checks `docs/traceability.md` before calling a case missing, and separates a possible bug from a missing test.
- [x] It only explores a shop on `localhost`. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Run on at least two features (for example, filters and cart) against the Compose stack. The card has the findings, each one reproduced by hand or with a command before it is reported.
- [x] The MCP's package, options and approval are checked against its official documentation.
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

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/98

**Done**
- `.mcp.json`: the Playwright MCP at 0.0.88, isolated, headless, only `http://localhost:*`, output in `.playwright-mcp/` (added to `.gitignore`).
- `.claude/skills/explore-feature/`: `SKILL.md` and five evaluation cases.
- `docs/ai-in-qa.md`, section `explore-feature`: use, approval of the server, the reason for each option, the CLI alternative, evaluation, real run and 13 proposals, all "pending".
- New card, Task 67: two bugs that break a written rule. **It still has to be added to `tasks/plan.md`**, which this task does not own.

**The owner has to approve the server, and that part is not verified.** The server was never approved, and no Claude session of this task loaded it. The runs used the same server, version and options through a throwaway script outside the repository, as the notes of this card allow. Not verified: the approval question, Claude Code starting this server, and the skill calling the real `mcp__playwright__*` tools. To check it: start the shop, open a new `claude` session in the root folder, approve `playwright`, and run `/explore-feature cart (story 12)`.

**Findings, repeated by hand against the Compose stack** (project `t61`, port 8061)

| Feature | Finding | How it was repeated |
|---|---|---|
| Filters | `%00` in `q`, `label` or `style` gives a 500 (Task 67) | `curl`, and the PostgreSQL error in the log |
| Filters and search | `％` and `＿` find all 66 records (Task 67; from a run without the skill) | `curl`, and `unaccent` in `psql` |
| Cart | The first add in two tabs at the same moment loses a record | Browser, 2 of 2. A first try failed because the delay was too short: both records stayed |
| Cart | After a lost answer, the page says that nothing changed, for a quantity and for an add | Browser, once each, then a reload |
| Cart | A second change is lost when the shopper leaves before the first answer | Browser, once |
| Cart | At 375 pixels, the "Quantity" label is far from its field | Screenshot |

The questions and missing cases are in the document. The four cart problems have no card: no document decides what must happen, so the owner decides first. The most useful one is the lost answer, because trying again adds a second copy.

**Official documentation checked** (2026-12-23)
- [Playwright MCP](https://github.com/microsoft/playwright-mcp): package, version, options, "not a security boundary", and MCP against CLI.
- [Claude Code, MCP](https://code.claude.com/docs/en/mcp#project-scope): interactive sessions ask, but **`claude -p` and the Agent SDK load the server without asking**. The document says so.
- [Permissions](https://code.claude.com/docs/en/permissions) and [skills](https://code.claude.com/docs/en/skills#frontmatter-reference): patterns for the tools of a server.
- Tried: other sites, `127.0.0.1`, `file://` and a `fetch` to another site are blocked. `npx` starts a server from Claude Code on Windows without `cmd /c` (with a fake server).

**Evaluation**
- New sessions (`claude -p --strict-mcp-config`, so `.mcp.json` was not loaded). Results and limits are in the document.
- Round 1: the runs without the skill found it in the working copy and used it, so they were thrown away. The following ones ran in a separate worktree of `main`.
- Round 2: without the skill, Claude found more. The plan of the skill got the connection, timing and control characters, and the final version ran again on filters, on the cart and on the record page, which was new.
- Limits: 13 of 13 calls that had to be denied were denied, and 4 of 4 harmless ones ran.

**Other checks:** the 33 common lines of the frontmatter are the same as in the document, no relative link is broken, and `traceability-check.mjs` passes. No code of the shop or its tests changed, so those suites were not run locally.

**Skills used**
- `anthropic-skills:skill-creator`: format of the evaluation cases, runs with and without the skill, and a second version after the comparison. Its viewer was not used, because it needs Python.
- `source-driven-development`: the pages above were read before writing `.mcp.json`, and what they do not say was tried.
- `security-and-hardening`: fixed version, only `localhost`, no signed-in browser, no tool that runs code outside the browser, and page text treated as data.
- `documentation-and-adrs`: the reason for each option is written down. No new ADR: ADR 0009 already covers the limits.
- Not used: `test-driven-development`, because no code changed.

**Remaining issues**
- The version of the MCP has to be raised by hand.
- The list of denied MCP servers goes by name, so a new kind of server is not covered.
- C7 has to run the skill with the approved server.
