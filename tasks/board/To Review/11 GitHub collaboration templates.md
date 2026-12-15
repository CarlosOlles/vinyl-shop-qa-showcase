# Task 11: GitHub collaboration templates

**Priority:** HIGH

[tag:phase-0] [tag:M]

**Description:** Templates and automation that make the repo work "like a real company": user story and bug report issue templates, a PR template and Dependabot.

**Acceptance criteria:**
- [x] User story template with Gherkin acceptance criteria and a "test layers" field.
- [x] Bug report template with expected/actual, steps, data, logs, Playwright trace, suspected root cause, version/commit and triage category (product, test, data, infrastructure, flaky).
- [x] PR template: what changes, how it was tested, affected layers, linked issue.
- [x] `dependabot.yml` for Gradle, npm and GitHub Actions (weekly).

**Verification:**
- [x] YAML files parse (`yamllint` or equivalent).
- [ ] Manual check on GitHub after Task 14a: the templates show up when creating an issue or PR.

**Dependencies:** 01, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/ISSUE_TEMPLATE/user-story.yml`
- `.github/ISSUE_TEMPLATE/bug-report.yml`
- `.github/pull_request_template.md`
- `.github/dependabot.yml`

**Estimated scope:** Medium

---

## Handoff (round 1, backlog-worker)

**Implementation summary**
- `.github/ISSUE_TEMPLATE/user-story.yml`: issue form with "As a / I want / so that" story, Gherkin acceptance criteria (`render: gherkin`, prefilled scenario skeleton), a "Test layers" checkbox field (unit, integration slice, service integration, contract, API E2E, UI E2E) and a required "Why these layers" field to enforce lowest-layer-first. Label `enhancement`.
- `.github/ISSUE_TEMPLATE/bug-report.yml`: issue form with triage category dropdown (product, test, data, infrastructure, flaky), where detected (PR, nightly, manual, production), version/commit, steps, expected, actual, test data, logs (`render: shell`), Playwright trace/report link, suspected root cause, and "test and layer that caught it" (feeds `docs/bug-log.md`). Label `bug`.
- `.github/ISSUE_TEMPLATE/config.yml`: `blank_issues_enabled: false` so the chooser offers only the two forms (API / `gh issue create --body` unaffected).
- `.github/pull_request_template.md`: what changes, linked issue (`Closes #`), affected layers checklist, how it was tested, plus a short quality checklist mirroring CLAUDE.md rules.
- `.github/dependabot.yml`: weekly updates for `gradle` (`/`, covers the version catalog), `npm` (`directories: /frontend, /e2e`) and `github-actions` (`/`); conventional commit prefixes `build` / `ci` with scope.

**Files changed**
- `.github/ISSUE_TEMPLATE/user-story.yml`, `.github/ISSUE_TEMPLATE/bug-report.yml`, `.github/ISSUE_TEMPLATE/config.yml` (new)
- `.github/pull_request_template.md` (new)
- `.github/dependabot.yml` (new)
- this card

**Tests and results**
- `yamllint` 1.x (default rules, line-length 160, document-start off, truthy keys unchecked) on `.github/`: passed, no warnings.
- `check-jsonschema --builtin-schema vendor.dependabot .github/dependabot.yml`: ok.
- `check-jsonschema --builtin-schema vendor.github-issue-forms` on both issue forms: ok.
- `check-jsonschema --builtin-schema vendor.github-issue-config` on `config.yml`: ok.
- Manual GitHub check (templates appear in the issue chooser / PR body): **not done yet**. GitHub only serves issue forms and the PR template from the default branch, so this can only be verified after the PR is merged into `main`. The reviewer (or owner) should open "New issue" and a new PR after merge.
- No build/test command exists yet (CLAUDE.md "Commands" is empty).

**Skills used:** source-driven-development (syntax checked against GitHub docs schemas via SchemaStore), git-workflow-and-versioning.

**Decisions**
- Only existing labels (`bug`, `enhancement`) are referenced; GitHub ignores non-existent labels in forms. Triage labels such as `flaky`, `product`, `test`, `data`, `infrastructure` do not exist yet; creating them is an outward-facing repo action needing owner confirmation (settings exception). Suggested follow-up (owner/Task 38): `gh label create flaky --color FBCA04 --description "Fails and then passes on retry"` and similar for the triage categories, then add them to the form if wanted.
- Dependabot `npm` lists `/frontend` (Task 06) and `/e2e` (Task 31) now so the AC is met; until those folders exist Dependabot logs them as missing for that ecosystem without affecting anything else.
- Blank issues disabled to keep the tracker "real-company" style.

**Documentation changes:** none outside owned paths. The templates carry their own explanatory comments. `docs/ai-assisted-development.md` and CLAUDE.md are not affected (no workflow or command change).

**Remaining issues:** manual post-merge check above; optional triage labels need owner approval.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/2 (title in commit-subject form so the squash commit follows the convention).
