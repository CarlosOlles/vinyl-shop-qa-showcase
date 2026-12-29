# Task 115: Sign-up and login pages

**Priority:** HIGH

[tag:phase-5] [tag:frontend] [tag:contract] [tag:M]

**Issue:** #167

**Description:** Pages to create an account and to log in, and a header that shows who is logged in and lets them log out.

**Acceptance criteria:**
- [ ] A shopper can sign up, log in and log out, and returns to the page they came from. That address can only be a page of the shop.
- [ ] An error from the API is shown next to the form, is announced to assistive technology, and keeps the email that was typed.
- [ ] The header shows the right links in both states and still fits a narrow screen with large text (Task 108).
- [ ] The forms work with the keyboard and with a password manager.
- [ ] The sign-up form says the length of the password, and that it cannot have accents, `ñ` or emojis, before the shopper types it.
- [ ] The pact has signing up, logging in, its 401, who is logged in, and logging out. One `@smoke` test signs up and logs in.
- [ ] Without a page to return to, or with one that is refused, the login leads to the catalogue.

**Verification:**
- [ ] `npm --prefix frontend test -- --coverage`, `run lint` and `run typecheck` pass.
- [ ] `./gradlew contractTest` passes and leaves no difference.
- [ ] Every Playwright test passes against the stack.
- [ ] `node .github/scripts/traceability-check.mjs` passes and `pr-gate` is green.

**Dependencies:** 114

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/login.html`, `frontend/signup.html`, `vite.config.ts`, and their pages in `frontend/src/pages/`
- `frontend/src/api/` (a new module and its pact), `frontend/src/layout/header.ts`
- `e2e/` (page objects, a fixture for a logged-in customer, a new test file)
- `docs/traceability.md`

**Estimated scope:** M

**Notes:**
- The browser tests create their customer through the API, except the ones about these pages.
- Logging out answers 204 without a body, and `sendJson` in `client.ts` always reads one.
- "Return to the page they came from" is a classic open redirect: test an address of another site.
