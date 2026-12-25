## Review (round 3, 2026-12-25): APPROVED

Reviewed at `ad88c8c`. The required change of round 2 is fixed at its cause: the page remembers that it emptied the field, and does not send it until the shopper edits it. No findings.

### Checked in Chromium, against my own stack

- **Enter twice** in the field: gaps of 0, 30, 60, 120, 200, 300, 600 and 1500 ms, with answers delayed by 0, 100 and 300 ms (24 combinations, so before and after the first answer). The success message always stays, there is no error, and an empty code is never sent.
- **A second Enter before the first answer** sends `VINYL10` twice, as the handoff says. The result is right.
- **Also right:** a double click, Enter twice on the button, and `NOPE` followed by `VINYL10` before its answer.
- **A field that the shopper left empty is still refused**, with the message of the API and `aria-invalid`:
  - on a new page, by Enter and by click;
  - after a code was applied, with a text typed and then deleted or cut;
  - after a removal, with a text typed and deleted;
  - after a refused code that the shopper deletes, also with another code applied before it;
  - when the shopper empties the field before the answer arrives.
- **After a removal, with the field untouched:** Enter sends nothing and `Discount code removed.` stays. The same code can be applied again. This follows from the rule and is acceptable.

### Other checks

- `npm --prefix frontend test`: 298 of 298. `run lint` and `run typecheck` pass in `frontend/`.
- Playwright: 24 of 24. `traceability-check.mjs` passes.
- **Mutations:** 5 of 5 fail a test (no reset on an edit, no check, a check for any empty field, each listener off).
- **Accessibility:** the announcement stays, and only a field that the shopper left empty is marked as wrong.
- **Scope:** the fix changes only `cart.ts`, its test and this card. The branch has only owned paths.
- **Not run by me:** `./gradlew contractTest` and the Java tests, because the fix does not touch them. Task 102 changed the API of the code on `main`, so the branch is updated with it and merged only with a green `pr-gate` on the result.
- **Skill record of the worker:** complete, with evidence.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`, `fixing-accessibility`.

## Review (round 2, 2026-12-25): CHANGES_REQUESTED

Reviewed at `28d86a6`, level with `main` (`f552c73`). Findings 1 and 2 of round 1 are fixed as they were asked. One required change is left: the limit in the handoff is the same bug, reached with the keyboard.

### Required

1. **Pressing Enter twice still shows an error for a code that was applied** (`frontend/src/pages/cart.ts`, the `submit` listener of `createDiscountCode`).
   - **Seen** in Chromium against the Compose stack: type `VINYL10` and press Enter twice, 60, 120, 200 or 300 ms apart. With answers delayed by 100 ms, it happens from 120 ms.
   - **Result:** the same as finding 1 of round 1. The page sends `VINYL10` and then an empty code. The success message is gone, the field is `aria-invalid`, and it says `code must not be empty.`. The code, the discount and the total stay right on the page.
   - **It does not happen** when the second press comes before the first answer: `VINYL10` is sent twice, and the result is right.
   - **Cause:** the page emptied the field, not the shopper. The fix recognises two gestures (`event.detail`, `event.repeat`) and not that cause. My round 1 text asked only for "the same gesture", so the worker did what it said.
   - **Suggested fix:** remember that the page emptied the field after applying a code. Until the shopper edits it, ignore a submit of the empty field, and keep the success message. This also covers the double click and the held Enter once the answer has arrived. Decide whether the two listeners are still worth keeping: they also avoid equal requests before the answer.
   - **What changes with it:** an empty submit right after a code was applied does nothing, instead of showing the message. A field that the shopper left or made empty must still get the message of the API. The last part of `is sent once by a double click, and its message stays` expects the opposite today, so move that check to a field the page did not empty.
   - **Test:** in `cart.dom.test.ts`, apply, wait for the answer, and submit again as a new gesture (`detail` 0). Expect one request, the message still there and no error. Then type a text, delete it and submit: the message of the API appears.
   - It blocks for the same reason as in round 1: the project does not merge a known bug without the owner's yes.

### Checked

- **Finding 1, in Chromium:** `dblclick` with 30 and 60 ms, two clicks 50, 120 and 250 ms apart, and Enter held in the field and on the button. Each sends one request and the success message stays.
- **Finding 2, in Chromium:** `NOPE` and then `VINYL10`, with answers delayed by 300 ms: no old error is left.
- **An empty code is still refused:** by click, by Enter and by double click on a new page, and by a click 900 ms after a code was applied. Each sends one empty code and shows the message of the API.
- **Mutations of the fix:** 6 of 6 fail a test (the click, the repeat, the repeat of any key, every Enter, the old error, a check for an empty field in the page).
- **Commands:**
  - `npm --prefix frontend test`: 292 of 292. `run lint` and `run typecheck` pass in `frontend/`.
  - Playwright against my own stack: 24 of 24.
  - `traceability-check.mjs` passes.
  - Not run: `./gradlew contractTest` and the Java tests, because the fix does not touch them. The `contract` job is green on this commit; `build-and-smoke` and `pr-gate` had not finished when I wrote this.
- **Scope:** the fix changes only `cart.ts`, its test and this card.
- **Skill record of the worker:** complete, with evidence.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`, `fixing-accessibility`.

## Review (round 1, 2026-12-25): CHANGES_REQUESTED

Reviewed at `643eb6f`, on top of `main` (`f552c73`). One required change; the rest of the task is good.

### Required

1. **A double click on "Apply code" shows an error for a code that was applied** (`frontend/src/pages/cart.ts`, the `submit` listener of `createDiscountCode`).
   - **Seen** in Chromium against the Compose stack: type `VINYL10` and double-click the button (`dblclick({ delay: 30 })`, also with 60, and two clicks 50, 120 or 250 ms apart).
   - **Result:** the code is applied, but the field is marked invalid, with `code must not be empty.` in red next to it. The success message is gone.
   - **Cause:** the first answer empties the field before the second click, which then sends `{"code":""}`. `change()` also clears the notice, so the announcement of the first criterion is lost. Holding Enter should do the same (not tried).
   - **Fix:** the second submit of the same gesture must not send the emptied field. The Remove button of a line already ignores a second click (`event.detail > 1`), but that alone does not cover a held Enter. An empty code that the shopper sends on purpose must still get its message.
   - **Test:** add the case to `cart.dom.test.ts`: apply, wait for the answer, send again as the second click. Expect one request, no error, and the message still there.
   - It blocks because the project does not merge a known bug without the owner's yes.

### Optional

2. **An old error can stay after a newer code was applied** (same function). Send `NOPE`, then `VINYL10` before the first answer arrives. `VINYL10` is applied and the field is empty, but it is still `aria-invalid`, with "Discount code NOPE was not found.". Seen with the first request delayed by 500 ms. Clearing the error of the field when a code is applied solves it, and it is the same function as finding 1.
3. **Nit:** `codeNote('')` is the same as `codeNote(null)`. If the answer to an empty code is lost and the cart has no code, the page says "Discount code removed.". Rare, no action needed.

### Questions of the dispatch

- **Leaving right after applying a code: acceptable, and not cheaply avoidable.**
  - Reproduced with a refused code whose request was held back: the cart page showed the cart after 5.4 s. On the catalogue the records appear at once, but "Add to cart" was sent only after 5.1 s, because it waits behind the read of the cart. The handoff does not mention this second cost.
  - It needs a refused code and leaving before the answer arrives, which normally takes milliseconds. Nothing is lost, and quantities already use the same limit.
  - The API has no way to ask whether a code was refused. Sending it again could undo a change of another tab, and a shorter limit would show a wrong total on a slow connection.
- **The pact tests can fail.** I broke the provider for each new interaction and ran `:app:contractTest`:
  - apply, with the code in small letters: fails on `$.discountCode`;
  - remove, without removing the code: fails, `null` expected;
  - expired code with 410 instead of 409: fails on the status;
  - unknown code with 500 instead of 404: fails on the status. Other wording of the 404 passes, on purpose (`problemBody`, api-conventions section 7).
  - Another path in the client makes the four consumer tests fail.

### Checked

- **Criteria:** all met except the announcement in finding 1. The page calculates no amount.
- **Commands**, in a clean worktree of `643eb6f`:
  - `npm --prefix frontend test` 288 of 288; `run lint` and `run typecheck` pass in `frontend/` and `e2e/`;
  - `./gradlew contractTest` 21 of 21, and `frontend/pacts/` has no difference;
  - Playwright 24 of 24 against my own stack;
  - `traceability-check.mjs` passes.
  - I did not run `:app:test`; `pr-gate` is green on this commit.
- **Mutations:** 13 in the store, the page and the view; 12 fail a test. The other one, without `if (subject === CODE_NOTE) continue;`, changes no result, because the comparison with `NaN` is always false.
- **Accessibility:** label, error linked to its field, `aria-invalid`, focus after a removal and visible names are right.
- **Security:** text of the API only through `textContent`, with a test; the note in localStorage is encoded; no secrets.
- **Scope:** only owned paths; `app/src/main` and `docs/openapi.yaml` are unchanged.
- **Documentation:** the header of the store and `docs/traceability.md` are right. No other document describes the cart page.
- **Skill record of the worker:** complete, with evidence.

**Skills used in the review:** `code-review-and-quality` (preloaded), `test-driven-development`, `fixing-accessibility`, `security-and-hardening`.

# Task 87: Discount code on the cart page

**Priority:** MEDIUM

[tag:phase-4] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #133

**Description:** The shopper types a code in the cart and sees the subtotal, the discount and the total.

**Acceptance criteria:**
- [x] The form has a label, works with the keyboard, and announces the result. A refused code shows the message of the API and stays in the field.
- [x] The page shows the three amounts of the server and never calculates one.
- [x] A code that expired inside the cart is still shown, with a message that says so.
- [x] The code can be removed, and it is still there after a reload.
- [x] The pact has applying, removing and a refused code, and `frontend/pacts/` is regenerated.
- [x] One UI E2E test applies a code, changes a quantity and checks the total.

**Verification:**
- [x] `npm --prefix frontend test`, `run lint` and `run typecheck` pass.
- [x] `./gradlew contractTest` passes and leaves no difference.
- [x] Every Playwright test passes against the stack.
- [x] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 86

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/pages/cart.ts`, `frontend/src/state/cart-store.ts`, `frontend/src/api/cart.ts` and their tests
- `frontend/pacts/`
- `e2e/tests/cart.spec.ts`, `e2e/pages/cart-page.ts`
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The store has one queue for all the changes of a cart. A code goes through it too.
- The note of Task 75 only knows a record and its quantity: decide what happens when the shopper leaves right after applying a code, and write it down.


## Handoff (round 1, 2026-12-25)

### What was done

- The cart page has a form for the code and shows the subtotal, the discount and the total as the server sends them. The page only adds the currency and the minus sign.
- A code in the cart is shown with a Remove button. An expired one says so in red.
- A refused code (400, 404, 409) stays in the field, with the message of the API next to it (`role="alert"`, `aria-describedby`, `aria-invalid`). Other errors go to the notice at the top and do not mark the field.
- Cart store: `applyDiscountCode` and `removeDiscountCode` use the queue of the cart. The note for the next page can now describe a code too.
- The pact has four more interactions: apply, remove, unknown code (404) and expired code (409). The provider test has four more states, which create their own codes.

### Decision: the shopper leaves right after applying a code

The code is treated like a quantity (Task 75). It is written in the header of `cart-store.ts`.

- The browser delivers the request although the page is gone, and the next page waits until the cart has the code, 5 seconds at most.
- **Cost:** if the shop refused the code, the next page cannot know it. It waits the 5 seconds, then shows the cart without the code and without the reason. This only happens when the shopper leaves before the answer arrives.
- **Rejected:** no waiting, because the page would show a total that is about to change. Sending the code again to find out, because another tab may have replaced it since.

### Other decisions

- The page does not check an empty code: the API answers `code must not be empty.` and the page shows it. So the rule is in one place.
- After a 404 the store reads the cart, because the API gives the same status for a missing cart and a missing code.
- `change()` in `cart.ts` now shows any 4xx next to its field, not only a 409. For quantities nothing else changes: the store already handles their 404.
- After the code is removed, the focus goes to the heading, as after removing a record.

### Checks

- `npm --prefix frontend test`: 288 of 288; 97.89% of lines with `--coverage`. `run lint` and `run typecheck` pass, also in `e2e/`.
- `./gradlew build`: passes. `:app:test` 512, contract 21; 0 failed, 0 skipped.
- `./gradlew contractTest`: passes. Run again after the commit, it leaves no difference.
- Playwright against my own stack (project `t87`, removed afterwards): 24 of 24.
- `traceability-check.mjs`: passes. `pr-gate` is checked on the pull request.
- In a real browser, with a script that is not in the repository: the form with Tab and Space, no sideways scroll at 375 and 320 pixels nor at 320 with the text at 200%, and a code that is still being saved when the next page reads the cart.
- The unit tests of the client, the store and the page were seen failing first. The UI test was written after the page, so I broke the page twice to check it: the form reloading the page, and the total showing the subtotal. It failed both times. The pact tests were not seen failing.

### Changed tests that already existed

- Example carts have the four new members, because the type requires them.
- `cart.test.ts`: `shows every line and the total the API sent` is now `shows every line and the amounts the API sent`, with two more amounts.

### Documentation

- `docs/traceability.md`: story #133 is complete, with the scenario "The cart page". `tasks/plan.md`: 87.
- `CHANGELOG.md` is not changed: it describes v1.0.0.

### Skills used

- `test-driven-development`: tests first for the client, the store and the page.
- `incremental-implementation`: client, store, page, pact, UI test; each one green before the next.
- `source-driven-development`: Pact matchers (docs.pact.io), `autocapitalize` (MDN) and the errors of a field (WCAG technique ARIA21).
- `frontend-ui-engineering`: existing spacing and colours, checked at 1024, 375 and 320 pixels.
- `fixing-accessibility`: names, error linked to its field, focus after a removal.
- `playwright-best-practices`: locators by role and assertions that wait.
- Not used: `api-and-interface-design` (the API does not change), `security-and-hardening` (the only new input is shown as text, and a test checks it).

- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/144

## Handoff (round 2, 2026-12-25)

### What was done

- **Finding 1:** one gesture sends the form once. The page ignores the second click of a double click on "Apply code" (`event.detail > 1`, as on Remove) and the repeats of a held Enter (`event.repeat`), in the field and on the button.
- An empty code sent on purpose still goes to the API and gets its message. For this reason the page does not check for an empty field.
- **Finding 2:** applying a code clears the error of the field, which can only be from an older code.
- **Finding 3 (nit):** not changed; the review asks for no action.
- **Limit:** two separate presses of Enter are two gestures. If the first answer arrives between them, the second sends an empty code and shows its message.

Files: `frontend/src/pages/cart.ts`, `frontend/src/pages/cart.dom.test.ts`.

### Checks

- Four new test cases in `cart.dom.test.ts`, seen failing first: the double click, Enter held in the field and on the button, and the old error.
- `npm --prefix frontend test`: 292 of 292. `run lint` and `run typecheck` pass.
- Playwright against my own stack (project `t87`, removed afterwards): 24 of 24.
- jsdom does not send a form with Enter, so I also tried it in Chromium, with a script that is not in the repository. With the fix disabled, a double click (30 and 60 ms) and a held Enter show `code must not be empty.`, and the held Enter sent 11 empty codes. With the fix, each sends one request and the success message stays. An empty code sent later, by click or by Enter, gets its message.
- `traceability-check.mjs`: passes.
- Not run: `./gradlew contractTest` and the Java tests, because the API client, the pact and the backend did not change. `pr-gate` runs them on the pull request.

### Documentation

- The header of `cart.dom.test.ts` names the new risk. `docs/traceability.md` is not changed: the scenarios are the same.

### Skills used

- `test-driven-development`: the four cases were red before `cart.ts` changed.
- `debugging-and-error-recovery`: the bug was reproduced in Chromium with the fix disabled, also with a held Enter, which the review had not tried.
- `frontend-ui-engineering`: behaviour checked in the browser with the mouse and the keyboard; no visual change.
- `fixing-accessibility`: `aria-invalid` and `aria-describedby` are removed with the old error, and the announcement stays.

## Handoff (round 3, 2026-12-25)

### What was done

- **Rule:** when a code is applied, the page empties the field and remembers it. Until the shopper edits the field, sending the form does nothing and the message stays. No time window. It covers a second Enter, another click, a double click and a held Enter.
- An empty field on a page just opened, or emptied by the shopper after an edit, is still sent and gets the message of the API.
- **After removing the code** the rule is the same, because the field was not edited: an empty submit does nothing and `Discount code removed.` stays. Typing the code again applies it.
- **The two listeners of round 2 stay**, only for the time before the answer: the field still has the code, and a double click or a held Enter would send it again. Their comment says so now.
- **What is left:** two separate presses of Enter before the first answer send the same code twice. The result is right, so it is not handled.
- This replaces the limit named in the handoff of round 2.

Files: `frontend/src/pages/cart.ts`, `frontend/src/pages/cart.dom.test.ts`.

### Tests

- Seen failing first: `keeps its message when the emptied field is sent by` Enter again and another click, and `can be applied again after it was removed, and an untouched field is not sent`.
- These passed before the fix, because they keep what already worked: the second click of a double click, the empty field on a new page, the text typed and deleted, and the double click before the answer.
- Five mutations of the final code (no reset on an edit, no check, a check for any empty field, each listener off): each fails a test. A sixth showed that a second condition of the check did nothing, so I took it out.
- `is sent once by a double click, and its message stays` of round 2 is replaced by these cases. Its last part expected the opposite of the new rule, as the review says.

### Checks

- `npm --prefix frontend test`: 298 of 298. `run lint` and `run typecheck` pass.
- Playwright against my own stack (project and image `t87`, removed afterwards; `vinyl-shop-app:local` has the same ID as before): 24 of 24.
- In Chromium, with a script that is not in the repository: Enter twice 60, 120, 200 and 300 ms apart, also with answers delayed by 100 ms; two clicks 900 ms apart; double click; Enter held in the field and on the button; `NOPE` and then `VINYL10`. In all of them the success message stays and there is no error. An empty field on a new page, and one typed and deleted, get the message of the API.
- `traceability-check.mjs`: passes.
- Not run: `./gradlew contractTest` and the Java tests, because nothing there changed. `pr-gate` runs them.

### Documentation

- Comments in `cart.ts` and the header of `cart.dom.test.ts`. No other document describes this.

### Skills used

- `test-driven-development`: the cases of the bug were red before `cart.ts` changed.
- `debugging-and-error-recovery`: the fix is for the cause, a field emptied by the page, and not for each gesture.
- `frontend-ui-engineering`: checked in the browser with the mouse and the keyboard; no visual change.
- `fixing-accessibility`: the announcement stays, and `aria-invalid` is set only for a field that the shopper left empty.
