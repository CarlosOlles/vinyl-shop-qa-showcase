# Task 98: Catalogue fits a narrow screen with large text

**Priority:** LOW

[tag:phase-4] [tag:bugfix] [tag:frontend] [tag:accessibility] [tag:S]

**Description:** With the text at 200% on a screen 375 pixels wide, the catalogue is 480 pixels wide: the cards are cut and the page scrolls sideways. Found by `explore-feature` at C7 and reproduced by hand.

**Acceptance criteria:**
- [x] At 375 and 320 pixels wide with the text at 200%, the catalogue page is not wider than the window, and no text of a card is cut.
- [x] At the normal text size, the columns of the list are the same as before.
- [x] A UI E2E test fails without the fix. Only a browser calculates the layout.

**Verification:**
- [x] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [x] `npm --prefix frontend run lint` passes, and `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/styles.css`
- `e2e/tests/navigation.spec.ts`

**Estimated scope:** S

**Notes:**
- Probable cause: `.record-list` uses `minmax(14rem, 1fr)`. The filter form uses `min(11rem, 100%)`, which avoids it.

## Handoff (2026-12-25, round 1)

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/126. The box of `pr-gate` above is for the reviewer, once the last run is green.

- **Cause:** the probable cause of the card was right, but it was not the only one. With `min(14rem, 100%)` alone, the page fits at 375 pixels and is still 336 wide at 320: the heading "Catalogue" and the title "Disintegration" (page 3) are single words wider than their line, and the pagination does not wrap.
- **Fix, in `frontend/src/styles.css`:** `min(14rem, 100%)` in `.record-list`, `overflow-wrap: break-word` in `main`, and `flex-wrap: wrap` in `.pagination`. `main` is shared, so the record and cart pages also break a word that does not fit. Nothing else changes there.
- **Decision:** at 320 pixels the words break without a hyphen ("Disintegrat-ion"). The alternative was a smaller heading, which would no longer be at 200%.
- **Tests:** `the catalogue fits a screen 375 / 320 pixels wide with the text at 200%` in `navigation.spec.ts`. They set the font size of the browser's settings through the DevTools protocol, which Playwright does not offer itself. The command is experimental, so the test first checks that the text really is at 200%. `CataloguePage` gets `cards`, and `goto` accepts a page number.
- **Seen failing:** with the original CSS both fail (480 instead of 375 and 320). With the word break switched off only in the cards, the 320 case fails and names "Disintegration".
- **Columns at the normal size:** the same before and after, at 320, 375, 480, 520, 768, 1024 and 1440 pixels. The pagination stays on one line at 320.
- **Checks:** every Playwright test 20 of 20 against the stack; the new ones 40 of 40 with `--repeat-each=20`; lint in `frontend` and `e2e`, type check of `e2e` and the traceability check pass. The four pages of the catalogue also fit at both widths, and with a wider font (Verdana), because the nightly runs on Linux with other fonts.
- **Not run locally:** the unit tests of the frontend and the backend; the pull request runs them. The new tests are `@regression`, so the pull request does not run them: the first run on Linux is the nightly.
- **Documentation:** none needed. No v1 scenario describes the layout, so `docs/traceability.md` stays the same.
- **Skills used:** `test-driven-development` (tests seen failing before the fix), `frontend-ui-engineering` (checked at 320, 768, 1024 and 1440 pixels), `fixing-accessibility` (smallest change, no new ARIA), `playwright-best-practices` (assertions that wait, page object).

## Review (2026-12-25): APPROVED

No blocking findings. Checked again by the reviewer against a stack of this branch (project `r98`, removed): 20 of 20 Playwright tests, the two new ones 20 of 20 repeated, and both lints. In screenshots, the cards are whole at 320 pixels with large text, and at 1280 pixels there are four columns. Failing without the fix was not repeated: the handoff shows it, and the 480 pixels were also measured by hand at C7.
