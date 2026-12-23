# Task 52: Show the QA setup in the README

**Priority:** MEDIUM

[tag:phase-1] [tag:docs] [tag:S]

**Description:** Owner request (2026-12-23). The project exists to show QA skills, but the README said that most of it did not exist yet and showed nothing. Open it with screenshots of the published report and of the pipelines, so that a visitor sees the test pyramid and the CI/CD without running anything.

**Acceptance criteria:**
- [x] Screenshots of the public report (pyramid, Allure overview, one test with its steps) and of the pipelines in GitHub Actions (pull request and nightly), with useful content in view.
- [x] The README explains the pyramid, the pipelines, the quality gates and the reporting, and links to the live pages.
- [x] Every image has alternative text, and the date of the screenshots is stated, because the numbers will change.
- [x] The outdated "work in progress" note is replaced by the real status.

**Verification:**
- [x] Every relative link and image in the README exists; the external links answer.
- [x] The README is readable on GitHub, seen in the branch of the pull request.

**Dependencies:** 36, 37

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`

**Estimated scope:** Small

## Handoff (round 1)

Done by the orchestrator directly, at the owner's request.

- **Sources:** nightly [51289711063](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063) and the site it published; pull request run [51281697492](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51281697492). Taken signed out, with Playwright, at double resolution and in the light theme.
- **Not included:** the Slack message. The owner asked for the two websites.
- **To renew the images:** take them again when the pipelines or the pyramid change noticeably. No script is kept, because the numbers in the live report are always current.
