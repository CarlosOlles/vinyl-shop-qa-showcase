# Task 01: Bootstrap the repository

**Priority:** HIGHEST

[tag:phase-0] [tag:human] [tag:S]

**Description:** Turn the folder into a Git repository connected to the existing public GitHub repo (`github.com/CarlosOlles/vinyl-shop-qa-showcase`, created by the owner with an MIT `LICENSE`; D8), with sensible defaults for a Windows + Linux (CI) monorepo. This bootstrap commit is the only one that goes to `main` directly. The repo is public, so it must be secret-free before the first push.

**Acceptance criteria:**
- [ ] `git init`, `origin` set to the GitHub repo, local `main` based on `origin/main` (the `LICENSE` commit is kept; no force-push).
- [ ] One bootstrap commit on top, following conventional commits, with the planning files already in the folder plus the files below.
- [ ] `.gitignore` covers Gradle, Node, IDEs, OS files, `.env` and `.env.*` **except `.env.example`** (Task 04 commits it), test reports, `tasks/.tasksmd-config/*` (keeping its `.gitkeep`), the whole `tasks/orchestration/` folder (orchestrator configuration and run state are private and never committed) and `.claude/settings.local.json` (personal Claude Code settings; the shared `.claude/skills/` arrive in Phase 3 and are committed).
- [ ] `.gitattributes` forces LF for `gradlew`, `*.sh` and source files, and CRLF for `*.bat`/`*.cmd`.
- [ ] `README.md` stub (English): what the project is, that it is a work in progress, links to the plan and the MIT licence, and that only this bootstrap commit went to `main` directly.
- [ ] The owner confirms before the push (outward-facing: the repo is public).

**Verification:**
- [ ] `git status` is clean after the commit; `git log --oneline origin/main..main` shows only the bootstrap commit before the push.
- [ ] `git check-ignore .env build/ node_modules/ tasks/orchestration/x .claude/settings.local.json` reports all five as ignored; `git check-ignore .env.example` reports nothing.
- [ ] Manual check: no secrets, personal data or local paths in the committed files.
- [ ] `git push origin main` succeeds without force.

**Dependencies:** None

**Parent:** None

**Children:** None

**Files likely touched:**
- `.gitignore`
- `.gitattributes`
- `README.md`

**Estimated scope:** Small

---

## Handoff (worker, round 1, 2026-12-15)

**Summary.** Folder initialised as a Git repo on `main`, `origin` = `https://github.com/CarlosOlles/vinyl-shop-qa-showcase.git`, fetched. Local `main` points at `origin/main` (`5a85326 Initial commit`, `LICENSE` only) and tracks it; the index was reset to that commit and `LICENSE` restored in the working tree, so the bootstrap commit goes on top with no force-push needed. Nothing is staged or committed: per the dispatch and the settings exception, the reviewer creates the bootstrap commit directly on `main` and runs `git push origin main` after approval.

**Files added/changed.**
- `.gitignore`: `.env` / `.env.*` with `!.env.example`; Gradle (`.gradle/`, `build/`, keeps `gradle/wrapper/gradle-wrapper.jar`); Node/Vite (`node_modules/`, `dist/`, `coverage/`, `.vite/`, logs, `*.tsbuildinfo`); test reports (`test-results/`, `playwright-report/`, `blob-report/`, `playwright/.cache/`, `allure-results/`, `allure-report/`, `.allure/`); IDEs (IntelliJ, VS Code except `extensions.json`, Eclipse, vim); OS files; `tasks/.tasksmd-config/*` with `!.gitkeep`; `tasks/orchestration/`; `.claude/settings.local.json`. Each block commented.
- `.gitattributes`: `* text=auto eol=lf`, explicit LF for `gradlew`, `*.sh` and source/config extensions, CRLF for `*.bat`/`*.cmd`, binary for jars, images and fonts.
- `README.md`: English stub (what it is, work in progress, links to plan, backlog and AI workflow doc, MIT licence, note that only the bootstrap commit went to `main` directly).
- `tasks/board/TODO/.gitkeep`: added so the lane survives when it empties (the other four lanes and `tasks/.tasksmd-config/.gitkeep` already existed).
- This card (moved TODO -> In Progress -> To Review, handoff).

**Verification run (pre-commit).**
- `git check-ignore -v .env build/ node_modules/ tasks/orchestration/x .claude/settings.local.json`: all five ignored. `git check-ignore .env.example`: nothing, exit 1. `tasks/.tasksmd-config/.gitkeep` not ignored; `tasks/.tasksmd-config/foo.json` ignored.
- `git add --dry-run -A`: 69 paths, none under `tasks/orchestration/`; list = planning files, docs, board cards and `.gitkeep`s, plus the three new files.
- Secret / personal-data / local-path scan (grep over every non-ignored file for user paths, drive letters, password/token/key patterns, webhook URLs, private keys): only prose mentions, no values. The public GitHub owner name appears in repo URLs and `LICENSE` (already public).
- Not runnable by the worker (reviewer, after committing): `git status` clean, `git log --oneline origin/main..main` shows only the bootstrap commit, `git push origin main` without force.

**Reviewer notes.** Suggested commit: `chore(01): bootstrap repository layout` with the `Co-Authored-By` trailer; stage with `git add -A` (the ignore rules keep `tasks/orchestration/` out; check `git status --short` after staging). `core.autocrlf=true` is set globally on this machine; `.gitattributes` `eol=lf` overrides it, so Git may print LF/CRLF warnings on `add` for files that currently have CRLF. Those are expected.

**Tests.** No build or test command exists yet (`CLAUDE.md` "Commands" is empty until Task 02); verification = the checks above.

**Skills used.** None needed beyond the project rules (git setup only).

**Decisions.** `eol=lf` applied to all text (not only the listed sources) so the working tree matches CI on Linux; `*.bat`/`*.cmd` override to CRLF. Did not ignore a generic `reports/` folder, to avoid hiding future committed docs; Gradle/PIT reports live under `build/`.

**Documentation.** `README.md` stub is the doc change. `CLAUDE.md` "Commands" unchanged: this task adds no build/test/run command.

**Remaining issues.** None. The owner already approved the push (settings, 2026-12-15).

---

## Review (reviewer, round 1, 2026-12-15): APPROVED

**Scope reviewed.** `.gitignore`, `.gitattributes`, `README.md`, the five lane `.gitkeep` files, `tasks/.tasksmd-config/.gitkeep`, this card, and every pre-existing planning file in the bootstrap set (`CLAUDE.md`, the plan, `tasks/README.md`, `tasks/plan.md`, all board cards, `docs/`).

**Acceptance criteria.**
- Repo initialised, `origin` = the public GitHub repo, local `main` == `origin/main` (`5a85326`, `LICENSE`) after a fresh fetch; nothing staged beforehand. Met.
- `.gitignore` covers Gradle, Node, IDEs, OS files, `.env`/`.env.*` with `!.env.example`, test reports, `tasks/.tasksmd-config/*` (keeps `.gitkeep`), `tasks/orchestration/`, `.claude/settings.local.json`; each block commented. Met.
- `.gitattributes`: LF for `gradlew`, `*.sh` and sources (plus `* text=auto eol=lf`), CRLF for `*.bat`/`*.cmd`, binaries marked; commented. Met.
- `README.md`: English stub with purpose, WIP notice, links to plan, backlog, AI workflow doc and MIT licence, and the bootstrap-only-to-main note. All link targets exist. Met.
- Owner push approval: recorded in the orchestration settings (2026-12-15). Met.

**Verification (run by the reviewer).**
- `git check-ignore -v .env build/ node_modules/ tasks/orchestration/x .claude/settings.local.json`: all five ignored. `git check-ignore .env.example`: nothing (exit 1).
- `git add --dry-run -A`: 67 paths, 0 under `tasks/orchestration/`; all five lanes (`TODO`, `In Progress`, `To Review`, `In Review`, `Done`) have a tracked `.gitkeep`.
- Secret / personal-data / local-path scan over all non-ignored files (user paths, drive letters, AppData, emails, password/token/secret/api key assignments, Slack webhook hosts, private keys, GitHub/Slack token prefixes): no values found. Only the public GitHub owner name in repo URLs (already public via the repo and `LICENSE`).
- `git status` clean and `git log --oneline origin/main..main` = only the bootstrap commit: checked after the commit, before the push.

**Findings.** None blocking. Non-blocking: none.

**Tests.** No build/test command exists yet (CLAUDE.md "Commands" is empty until Task 02); verification is the checklist above.

**Documentation.** README stub is the documentation change; CLAUDE.md "Commands" correctly unchanged (no command added).
