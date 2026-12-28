# Task 107: Nightly at 00:45 Madrid time

**Priority:** MEDIUM

[tag:phase-4] [tag:ci] [tag:docs] [tag:S]

**Description:** The nightly is scheduled for 01:07 UTC and starts hours later. The owner asked on 28 December 2026 to schedule it for 00:45.

**Acceptance criteria:**
- [x] `nightly.yml` is scheduled for 00:45 in Madrid, in summer and in winter.
- [x] The comments and documents that name the time are up to date, and still say that GitHub does not guarantee it.

**Verification:**
- [x] `actionlint` 1.7.12, the version of the pipeline, accepts the workflow.
- [ ] `pr-gate` is green.
- [ ] After the merge, the next scheduled run starts at 00:45 or later. Schedules only run on `main`, so this cannot be tried on the branch.

**Dependencies:** None

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`, `docs/test-strategy.md`, `CLAUDE.md`

**Estimated scope:** S

## Handoff (round 1)

**Summary.** The schedule is now `45 0 * * *` with `timezone: "Europe/Madrid"`, so the hour does not move with daylight saving time. GitHub documents this field in its [workflow syntax](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#onschedule).

**Tests.** `actionlint` accepts the file, and rejects it with a wrong time zone name, so it does check the field. No code changed, so no suite was run.

**Remaining.** An earlier schedule does not remove the delay of GitHub: the run can still start hours later.

**Skills used:** ci-cd-and-automation (lint before the push, official documentation of the field).
