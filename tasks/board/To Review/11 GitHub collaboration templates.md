# Task 11: GitHub collaboration templates

**Priority:** HIGH

[tag:phase-0] [tag:M]

**Description:** Templates and automation that make the repo work "like a real company": user story and bug report issue templates, a PR template and Dependabot.

**Acceptance criteria:**
- [ ] User story template with Gherkin acceptance criteria and a "test layers" field.
- [ ] Bug report template with expected/actual, steps, data, logs, Playwright trace, suspected root cause, version/commit and triage category (product, test, data, infrastructure, flaky).
- [ ] PR template: what changes, how it was tested, affected layers, linked issue.
- [ ] `dependabot.yml` for Gradle, npm and GitHub Actions (weekly).

**Verification:**
- [ ] YAML files parse (`yamllint` or equivalent).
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
