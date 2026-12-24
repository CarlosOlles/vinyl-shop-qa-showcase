# Task 98: Catalogue fits a narrow screen with large text

**Priority:** LOW

[tag:phase-4] [tag:bugfix] [tag:frontend] [tag:accessibility] [tag:S]

**Description:** With the text at 200% on a screen 375 pixels wide, the catalogue is 480 pixels wide: the cards are cut and the page scrolls sideways. Found by `explore-feature` at C7 and reproduced by hand.

**Acceptance criteria:**
- [ ] At 375 and 320 pixels wide with the text at 200%, the catalogue page is not wider than the window, and no text of a card is cut.
- [ ] At the normal text size, the columns of the list are the same as before.
- [ ] A UI E2E test fails without the fix. Only a browser calculates the layout.

**Verification:**
- [ ] Every Playwright test passes against the stack, and the new one passes with `--repeat-each=20`.
- [ ] `npm --prefix frontend run lint` passes, and `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/styles.css`
- `e2e/tests/navigation.spec.ts`

**Estimated scope:** S

**Notes:**
- Probable cause: `.record-list` uses `minmax(14rem, 1fr)`. The filter form uses `min(11rem, 100%)`, which avoids it.
