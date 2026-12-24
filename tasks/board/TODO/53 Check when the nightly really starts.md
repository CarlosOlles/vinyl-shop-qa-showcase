# Task 53: Check when the nightly really starts

**Priority:** LOW

[tag:phase-1] [tag:ci] [tag:docs] [tag:XS]

**Description:** Proposed by checkpoint C6 and accepted by the owner on 2026-12-23. `docs/test-strategy.md` says that the nightly "starts shortly after 02:00 in Madrid", but the first scheduled run ([51273134268](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51273134268)) started at 07:10 UTC, six hours after its time of 01:07 UTC. GitHub does not guarantee the start time of a schedule, and one run is not a pattern. That run was also earlier than the Slack secret and GitHub Pages, so no scheduled run has published the report and posted to Slack yet.

**Acceptance criteria:**
- [ ] The start times of at least three scheduled runs are recorded in this card. (It was five; the owner accepted three on 2026-12-24.)
- [ ] The documents and the comments in `nightly.yml` say what really happens, or the schedule changes, with the reason written down.
- [ ] A scheduled run has published the report and posted to Slack without anyone starting it.

**Verification:**
- [ ] `gh run list --workflow nightly.yml --event schedule` shows the runs in the card.
- [ ] The owner confirms that the Slack message of a scheduled run arrived.

**Dependencies:** 35, 36, 37

**Parent:** None

**Children:** None

**Files likely touched:**
- `docs/test-strategy.md`, `CLAUDE.md`
- `.github/workflows/nightly.yml` (only if the time changes)

**Estimated scope:** XS, spread over at least three nights
