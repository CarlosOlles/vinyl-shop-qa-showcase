# Task 25: Frontend record detail page

**Priority:** MEDIUM

**Issue:** #9

[tag:phase-1] [tag:frontend] [tag:S]

**Description:** Record detail page (`record.html?id=<id>`) reached from the catalogue, showing every field and an "Add to cart" button (wired in Task 27); a missing or invalid id shows a friendly message.

**Acceptance criteria:**
- [x] `getRecord` in the API client; detail page reads `id` from the query string and shows all fields and the formatted price.
- [x] Not-found state for a missing record (404) and for a missing or malformed `id` (no API call).
- [x] Vitest tests for rendering and the not-found states.

**Verification:**
- [x] Tests pass: `npm --prefix frontend test`
- [x] Manual check: opening `record.html?id=<id>` directly (deep link) and reloading it both work.

**Dependencies:** 18, 24

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/record.html`
- `frontend/src/api/records.ts`
- `frontend/src/pages/record-detail.ts`
- `frontend/src/pages/record-detail.test.ts`

**Estimated scope:** Small

## Handoff (round 1)

**Summary:** `record.html?id=<id>` now shows the record (title, artist, price, year, label, style, format, availability with stock) and an "Add to cart" button. A missing or malformed id, or a 404, shows "Record not found" with a link to the catalogue; any other failure shows an error with "Try again". The tab title follows the content.

**Files changed**
- `frontend/src/api/records.ts` (+ test): `getRecord(id)` and the `RecordDetail` type.
- `frontend/src/pages/record-detail-view.ts` (logic, no DOM), `record-detail.ts` (entry, builds elements), `record-detail.test.ts`. The placeholder entry `record.ts` is deleted.
- `frontend/src/shared/dom.ts`, `frontend/src/shared/price.ts`: `element`/`link` and the price format moved out of `catalogue.ts` / `catalogue-view.ts`, which now import them; catalogue behaviour is unchanged.
- `frontend/record.html` (new entry script, meta description; same `<title>`), `frontend/src/styles.css`.

**Tests and results**
- `npm --prefix frontend test`: 53/53 passed (18 new). `npm --prefix frontend run lint` and `run build` (includes the type check): clean.
- `./gradlew :api-tests:apiSmokeTest build` with the Compose stack up: BUILD SUCCESSFUL; JUnit reports 274 tests, 0 skipped, 0 failures.
- Manual check in a browser on the Compose stack: `record.html?id=1` opened directly and reloaded; `?id=999999` (API 404), `?id=abc` (no `/api/` request) and no `id` show not found; the link from the catalogue opens the detail; no horizontal scroll at 320px. The only console message was the browser's own log of the 404. The stack was stopped afterwards.
- Not checked in a browser: the error state and its "Try again" button (the view is unit tested, the button wiring is not).

**Skills used**
- test-driven-development: the `getRecord` test failed with "getRecord is not a function", and `record-detail.test.ts` failed on the missing module, before the code existed.
- incremental-implementation: two slices, API client first (36/36), then the page (53/53).
- frontend-ui-engineering: loading, not-found and error states, existing CSS tokens, 320px check.
- fixing-accessibility: one `h1` per state, `dl` for the fields, `role="status"`/`role="alert"`, reason of the disabled button linked with `aria-describedby`.
- anthropic-skills:built-in-browser: used for the manual check.

**Decisions**
- "Add to cart" is disabled with the visible note "Online ordering is not available yet." An enabled button that does nothing would look broken. Task 27 enables it, removes the note and decides what a sold-out record does.
- Ids above 2^53 - 1 count as malformed: JavaScript would round them to another record's id.
- Logic is tested as view models in Node, as in Task 24 (`vitest.config.ts`, no jsdom); the DOM wiring is left to Playwright (Tasks 31-32).

**Documentation:** none needed. No new command, configuration or endpoint, and `app/README.md` already lists `/record.html`.

**Remaining issues:** after "Try again", keyboard focus returns to the page body because the button is replaced. The catalogue page behaves the same, so it is best fixed on both together.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/47 (branch `feat/25-record-detail-page`)

## Review (round 1): APPROVED

Reviewed PR #47 at 5674816 with `main` (e9e37fb) merged in. No blocking findings.

**Acceptance criteria**
- `getRecord`, `id` from the query string, all fields and price: met. The fields match `RecordDetailDto`.
- Not-found for a 404 and for a missing or malformed `id` without an API call: met.
- Vitest tests for rendering and not-found: met at view-model level, the layer the project chose (`vitest.config.ts`, no jsdom).

**Evidence**
- `npm --prefix frontend test`: 53/53 passed, 0 skipped. `run lint` and `run build`: clean.
- Mutation probes on `record-detail-view.ts` (safe-integer guard, id pattern, both parts of the 404 check, two stock boundaries, a dropped field): 7 of 7 caught by the tests.
- Error state, which the worker had not checked: the unit tests cover the view but not the button. Checked in a browser with the built page and a stub API. A 500 shows the API's detail in a `role="alert"`; "Try again" shows the loading state and then the record. A dropped connection shows the generic message and "Try again".
- Not run locally: Gradle build and API smoke tests. They passed in CI on 5674816 and must pass again on the updated branch before the merge.

**Axes**
- Security: API text is set with `textContent`; markup in the artist and in the error detail was shown as plain text in the browser. The id is validated before it goes into the URL. No secrets, no new dependencies.
- Accessibility: one `h1` per loaded state, `dl` for fields, status and alert roles, and the reason for the disabled button is linked with `aria-describedby`.
- Architecture: moving `element`/`link`/`formatPrice` to `src/shared/` removes duplication; the catalogue's behaviour is unchanged.
- Scope: only `frontend/**` and this card. No skipped tests, suppressions or fixed waits.
- Documentation: leaving the docs unchanged is right; no command, configuration or endpoint changed.
- Worker's skill record: present, with evidence, and covers the change type.

**Non-blocking**
- Optional: "Try again" drops keyboard focus to the page body, here and on the catalogue page. Fix both together (the worker noted it too).
- FYI: Task 31 or 32 should cover the "Try again" wiring, which no automated test exercises.

**Skills invoked:** test-driven-development, frontend-ui-engineering, fixing-accessibility, security-and-hardening, anthropic-skills:built-in-browser; code-review-and-quality (preloaded).
