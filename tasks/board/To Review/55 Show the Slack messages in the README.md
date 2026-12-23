# Task 55: Show the Slack messages in the README

**Priority:** LOW

[tag:phase-1] [tag:docs] [tag:XS]

**Description:** Owner request (2026-12-23): add two screenshots of the nightly's Slack message to the README, next to the nightly pipeline (Task 52).

**Acceptance criteria:**
- [x] Both screenshots are in the README, with alternative text and a link to their run.
- [x] They show no webhook, workspace name or other private data.

**Verification:**
- [x] The images match the runs: commit, duration and numbers per layer.

**Dependencies:** 37, 52

**Parent:** None

**Children:** None

**Files likely touched:**
- `README.md`, `docs/images/`

**Estimated scope:** XS

## Handoff (round 1)

- **Source:** the owner's own screenshots of runs [51289711063](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51289711063) and [51294499773](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51294499773), given to be published here. Only a few pixels at the edges were cut, to remove a stray border.
- **In view:** the Slack app's name and picture, the time and the message. Nothing else.
- **`tasks/plan.md`:** the line of this task is added by the pull request of checkpoint C6, together with Tasks 53 and 54.

**Skills used**

- documentation-and-adrs: its prose review (exact numbers, no stronger claim than the evidence) was applied to the new text and the alternative texts.
