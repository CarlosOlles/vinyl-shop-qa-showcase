## Review report (2026-12-24, round 1): APPROVED

Reviewed: `ea79b0f` merged with `main` at `8e9f487` (Task 71), in the task's worktree.

**Findings:** none blocking.
- **Nit:** `quantityLabel` (`e2e/pages/cart-page.ts`) is the only text selector in `e2e/`, and `e2e/README.md` names only roles and test ids. It is right here, because the test is about the visible text and a changed text makes it fail. The README could say so the next time it is edited; it is outside this task's paths.

**Checked by running it**
- The new test fails against a stack built from `main`: `apart: label x 298-359, y 243-267; field x 16-120, y 304-334`, and the same for the second line. Against the branch it passes, also 5 of 5 repeated.
- `npm --prefix e2e test`: 17 of 17. `npm --prefix frontend test`: 199 of 199. Lint and type check pass in both. `traceability-check.mjs` passes.
- Positions measured before and after at 320, 340, 360, 375, 390, 414, 430, 480, 600, 768 and 1280 pixels, with a very long title and with the error message shown:
  - after the change, the label is always beside its field, 16 pixels away, and the page never scrolls sideways;
  - from 340 to 430 pixels the old layout was broken, so the fix covers more than 375;
  - at 320 and from 480 pixels up, every measured position is the same as before;
  - the error message keeps its own full row.
- "Remove" on its own row from 340 to 414 pixels is acceptable: it stays inside its line, above the border, and 320 already had the amount and "Remove" below the field.

**Accessibility:** `for`/`id`, names, element order and the error's description are unchanged; the `div` adds no role.

**Tests:** right layer (jsdom has no layout), header updated, retrying assertion, no fixed wait, nothing weakened.

**Worker's skill record:** complete and with evidence. **Documentation:** no change needed, checked.

**Skills invoked:** `code-review-and-quality` (preloaded), `review-test-pr` (0 blocking, 1 not blocking: the nit above), `fixing-accessibility`, `playwright-best-practices`.

# Task 69: Quantity label next to its field on a phone

**Priority:** LOW

[tag:phase-3] [tag:bug] [tag:frontend] [tag:ui-e2e] [tag:XS]

**Description:** On a screen 375 pixels wide, the "Quantity" label of a cart line starts at 298 pixels and its field at 16, on the next row, so they do not look related. `.cart-line` is a flex container that wraps, and the label and the field are separate items. Screen readers are not affected. From `explore-feature-6` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [x] At 375 pixels, the label of every cart line is directly above or beside its field.
- [x] A UI E2E test with that screen size checks the position of both, and was seen failing before the fix. Only a real browser computes the layout.
- [x] On a wide screen the line looks as before, and the label is still tied to its field.

**Verification:**
- [x] Screenshots of the cart at 375 and 1280 pixels, before and after.
- [x] `npm --prefix frontend run lint`, `npm --prefix e2e run lint` and `run typecheck` pass, `npm --prefix e2e test` passes against the stack, and `pr-gate` is green.

**Dependencies:** 27, 32

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/styles.css`, `frontend/src/pages/cart.ts`
- `e2e/tests/cart.spec.ts`, `e2e/pages/cart-page.ts`

**Estimated scope:** XS

**Notes:**
- Task 68 also edits `cart.ts` and `cart.spec.ts`: do not run both at the same time.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/111

**Done**
- `cart.ts`: the label and its field are inside one `<div class="quantity">`, so they are a single item of the flex line and cannot wrap onto different rows. The `for`/`id` pair, the names and the order of the elements did not change.
- `styles.css`: `.cart-line .quantity` keeps the 16 pixels that were between them.
- `cart.spec.ts` and `cart-page.ts`: the test `on a phone, the quantity label of every line is next to its field` (`@regression`) and the locator `quantityLabel`.

**Seen on the screen**

| Width | Before (first line) | After |
|---|---|---|
| 375 | label x 298, y 243; field x 16, y 301 | label x 16, y 304; field x 93, y 301 |
| 320, 768, 1280 | - | the screenshot is the same file, byte for byte |

At 375 pixels "Remove" no longer fits beside the amount and moves to its own row, as it already does at 320 together with the amount. Each line is 38 pixels taller. Clicking the label still puts the focus in its field at the four widths, and the error message of the field still takes a whole row.

**Screenshots** (local, not committed)
- `C:/Users/chevy/AppData/Local/Temp/claude/s/159615898241/scratchpad/t69/cart-375-before.png`, `C:/Users/chevy/AppData/Local/Temp/claude/s/159615898241/scratchpad/t69/cart-375-after.png`
- `C:/Users/chevy/AppData/Local/Temp/claude/s/159615898241/scratchpad/t69/cart-1280-before.png`, `C:/Users/chevy/AppData/Local/Temp/claude/s/159615898241/scratchpad/t69/cart-1280-after.png`
- also 320 and 768, and `*-after-error.png` with the message of a quantity of 0

**Tests**
- Red before the fix, against a stack built from the old code: `apart: label x 298-359, y 243-267; field x 16-120, y 304-334`, and the same for the second line. Green after it, and 10 of 10 with `--repeat-each=10`.
- `npm --prefix e2e test` against the rebuilt stack: 17 of 17. `npm --prefix frontend test`: 196 of 196. Lint and type check pass in both. `traceability-check.mjs` passes.
- `pr-gate`: see the checks of the pull request.

**Skills used**
- `write-tests`: wrote the test and the locator, and left the test red because the shop had the bug.
- `test-driven-development`: the test was seen failing before `cart.ts` was changed.
- `frontend-ui-engineering`: checked at 320, 375, 768 and 1280 pixels, with the existing spacing token.
- `fixing-accessibility`: native label kept, no ARIA added; the label was clicked to check that it opens its field.
- `playwright-best-practices`: text and role locators, a retrying assertion, and the repeated run.
- `incremental-implementation`: one slice, test then fix.

**Decisions**
- A wrapper and not a media query: it works at every width, and only CSS cannot join two separate flex items.
- `cart.dom.test.ts` did not need a change.

**Documentation:** no change. `docs/traceability.md` lists the scenarios of the stories, and none is about layout. No command or limit changed.

**Remaining:** the test looks at where the label is, not at whether it can be read: a label made invisible in the same place would pass.
