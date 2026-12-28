# Task 108: Narrow screen tests pass with a visible browser

**Priority:** MEDIUM

[tag:phase-4] [tag:e2e] [tag:S]

**Description:** On 28 December 2026 the owner ran `npx playwright test --headed --workers=1` on Windows, and the two tests `the catalogue fits a screen 375 / 320 pixels wide with the text at 200%` failed. They had always passed in the nightly.

**Acceptance criteria:**
- [x] Both tests pass with and without a visible browser.
- [x] They still fail when the page is wider than the screen, in both modes.
- [x] The regression tests pass once in the pull request pipeline, in both modes.
- [x] The temporary steps of `pr.yml` are removed before the merge.

**Verification:**
- [x] The whole e2e suite passes headless and headed, and lint and type check are clean.
- [ ] `pr-gate` is green.

**Dependencies:** None

**Parent:** None

**Children:** None

**Files likely touched:**
- `e2e/tests/navigation.spec.ts`, `frontend/src/styles.css`, `.github/workflows/pr.yml` (temporary)

**Estimated scope:** S

## Handoff (round 1)

**Cause on Windows.** The test was wrong, not the shop. It compared the width of the page with the width of the window. With a visible browser on Windows, the vertical scrollbar takes 15 of those pixels (360 of 375, 305 of 320). Without a window, as in the nightly, Playwright hides the scrollbar, so both widths were the same.

**Fix of the test.** Two exact checks take the place of one: the window has the width under test, and the page is as wide as the space it has. Without a scrollbar this is the same as before.

**It can still fail.** With a style, injected for a moment, that makes the page 1 pixel too wide, both tests failed headless and headed. With a window of another width they failed too.

**Defect of the shop, found by the pipeline.** With a visible browser on Linux, the test of 320 pixels still failed: the page needed 314 pixels and had 305. The two links of the header could not wrap, and the letters of Linux are wider. Repeated on Windows with the font Verdana: 312 of 305. Now the links wrap (`flex-wrap` in `styles.css`), and the page needs 305 of 305, and 290 of 290. It is small: it needs text at 200%, a screen of 320 pixels and a scrollbar that takes space.

**New case.** The test also runs at 305 pixels, so the nightly, which has no scrollbar, can find this defect. On Windows, with narrower letters, that case passed before the fix too.

**Pipeline.** `pr.yml` only runs `@smoke`, so two temporary steps run the regression tests in both modes. They passed, 24 of 24 in each mode, in [this run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52257564724), and were removed after it.

**Skills used:** fix-broken-test (the fix of the test and its proof), ci-cd-and-automation.
