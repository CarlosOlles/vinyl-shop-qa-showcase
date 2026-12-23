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

## Review (round 1, 2026-12-23)

**Verdict: APPROVED.** No blocking findings. Reviewed at `b001dae`. No suite was run locally: only the README, two images and this card change.

- **Private data:** both images were opened. They show the Slack app's name and picture, the time and the message; no webhook, workspace, channel or person's account. The PNG files carry no text or EXIF metadata.
- **Numbers:** commit, branch and the count of each layer match the logs of runs 51289711063 and 51294499773, and both logs say "Posted to Slack." The times in the images fit the end of each run.
- **Duration:** the messages say 3 min 16 s and 3 min 37 s, and GitHub shows 3 min 18 s and 3 min 39 s. This is expected: the message is written before the run ends.
- **Alternative texts:** they have the same data as the images, including the time, the commit and the duration.
- **Links:** each image leads to the run it shows, and both image paths exist.
- **Text:** the new sentence is accurate, and in the right place, after the nightly pipeline.
- **Limit, already recorded:** both messages come from nightlies started by hand. The README does not say otherwise; Task 53 follows up the first scheduled one.

**Skill record:** present, with evidence, and suited to a documentation change. **Skills used in this review:** code-review-and-quality (preloaded), documentation-and-adrs.
