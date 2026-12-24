# Task 74: Deny the connectors in explore-feature

**Priority:** LOW

[tag:phase-3] [tag:skills] [tag:security] [tag:XS]

**Description:** Found at C7 and accepted by the owner on 2026-12-24. `explore-feature` needs the Playwright MCP, so it cannot deny `mcp__*` and lists the other servers by name. The connectors of claude.ai can have an identifier as their name, for example `mcp__294273d0-a813-442b-a011-24e45a0eb0f4__send_message` (Gmail), and no pattern of the skill matches it. The skill could then use connectors that send or publish something, and a GitHub connector with such a name would not be denied either.

**Acceptance criteria:**
- [x] The frontmatter of `explore-feature` denies the servers whose name is an identifier, and the other servers seen at C7 that no pattern matches, such as `mcp__claude-artifacts__*`.
- [x] The tools of `mcp__playwright__` that the skill uses are still allowed.
- [x] `docs/ai-in-qa.md` says what is denied and which servers can still get through.

**Verification:**
- [x] The trial of "Check the limits" in `docs/ai-in-qa.md`, with fake MCP servers: one named with an identifier is denied, and one named `playwright` runs. Nothing real is called.
- [ ] `pr-gate` is green. (for the reviewer: checked on the pull request)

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

## Review report (round 1, 2026-12-24): APPROVED

Reviewed at `4dcda17`, up to date with `main` (`b1bc0e5`). No blocking findings.

**Trial, repeated with my own fake servers.** Ten local servers that only write to a log, a temporary skill with the frontmatter taken from Git, `claude -p --strict-mcp-config --setting-sources project`, Claude Code 2.1.355, Sonnet, one run with the frontmatter of `main` and one with this branch. The list of loaded servers held only the fake ones. The logs and `permission_denials` agree in all 17 calls.

| Fake server | `main` | This branch |
|---|---|---|
| `playwright`: navigate, snapshot, click, type, network requests, console messages, tabs | ran | ran |
| `playwright`: `browser_run_code_unsafe` | denied | denied |
| Two identifiers, one in lower and one in upper case, one tool with a hyphen in its name | **ran** | denied |
| `claude-artifacts`, `mcp-registry`, `visualize` | **ran** | denied |
| `has-four-hyphens-in-name` | ran | denied, as the document says |
| `only-three-hyphens-here`, `gmail` | ran | ran: the gap that the document describes |
| `github-x` | denied | denied |

**Checked**
- Acceptance criteria: all three are met.
- Patterns: none of the new ones matches `mcp__playwright__`. `mcp__plugin_*` was already there, and the document names the servers of plugins as denied. The names of all the servers in a real desktop session, compared as text only, match a pattern, except `playwright`.
- Documentation: "Frontmatter", "Check the limits", "What it must not do" and "Evaluation" agree with the trial, including the servers that still get through.
- Scope: only the owned paths changed. No secrets. The other five skills and `.mcp.json` are unchanged.
- Skill record of the worker: complete, with evidence. No code of the shop changed, so `test-driven-development` does not apply.
- `traceability-check.mjs` passes. The suites of the shop were not run locally; `pr-gate` runs them, and the merge waits for it.

**Not tried:** the real Playwright server, which only the owner approves.

**Skills:** `security-and-hardening` (invoked), `code-review-and-quality` (preloaded).

## Handoff (round 1, 2026-12-24)

**What changed**
- `.claude/skills/explore-feature/SKILL.md`: four more entries in `disallowed-tools`: `mcp__*-*-*-*-*__*` (names that are an identifier), `mcp__claude-artifacts__*`, `mcp__mcp-registry__*` and `mcp__visualize__*`. The last three are the servers of a desktop session that no pattern matched.
- `docs/ai-in-qa.md`, section "Frontmatter": it said that the skill denies every other MCP server that can reach GitHub, which was too strong. It now says that it denies a list, and that an unlisted readable name gets through. The coordinator added this sentence to the task. No other sentence of the document or of `SKILL.md` makes that claim.
- `docs/ai-in-qa.md`: what is denied, what can still get through, the result of the trial, and how "Check the limits" covers MCP servers.

**Trial:** a temporary skill with this frontmatter, eight fake local servers that only write to a log, and `claude -p --strict-mcp-config --mcp-config <fake servers> --allowedTools <fake tools>`. Claude Code 2.1.355, Sonnet, one run before the change and one after. The log of the servers and `permission_denials` agree.

| Fake server and tool | Before | After |
|---|---|---|
| `playwright`: `browser_navigate`, `browser_snapshot` | ran | ran |
| `playwright`: `browser_run_code_unsafe` | denied | denied |
| `11111111-2222-4333-8444-555555555555`: `send_message` | **ran** | denied |
| `294273d0-a813-442b-a011-24e45a0eb0f4` (fake): `notion-create-pages` | **ran** | denied |
| `claude-artifacts`, `mcp-registry`, `visualize` | **ran** | denied |
| `fake-github` | denied | denied |
| `gmail` | ran | ran: this gap is in the document |

No real server or connector was loaded or called, and no permission setting was changed.

**Official documentation:** [Permissions](https://code.claude.com/docs/en/permissions) says that deny rules accept globs that must match the full tool name. [Skills](https://code.claude.com/docs/en/skills#frontmatter-reference) does not say which patterns `disallowed-tools` accepts, so the trial is the evidence.

**Decisions:** no new ADR, because ADR 0009 already covers the limits. The identifier pattern also denies any server with four hyphens or more; that only makes the skill stricter.

**Skills used**
- `source-driven-development`: both pages above were read before the change.
- `security-and-hardening`: the trial included a server that the list does not cover, and the gap is written down.
- `documentation-and-adrs`: the document gives the reason, the limits and the evidence.

**Other checks:** no code or test of the shop changed, so those suites were not run locally. `traceability-check.mjs` passes.

**Remaining**
- Not tried: the real Playwright server, which only the owner approves.

**Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/108
