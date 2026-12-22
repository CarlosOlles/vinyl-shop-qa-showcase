## Review (round 1): APPROVED

Reviewed at `46c6f02`, level with `main` (`2931611`). No blocking findings.

**Tests run by the reviewer**

- Frontend: `npm test -- --coverage` 177 of 177, 97.26% of lines (534 of 549). Lint and typecheck pass in `frontend/` and `e2e/`.
- Playwright: 15 of 15 against the image built from this branch (Compose project `review48`, ports 18080 and 15432, since removed).
- `./gradlew build` was not run locally. It passed in CI on `46c6f02`, with `pr-gate` green.

**Rules broken by the reviewer** (13 temporary changes, all restored). Each one failed the intended test:

| Rule | Change | Failing test |
|---|---|---|
| #8 error status | Status ignored by the client; error shown as an empty list | `shows an error instead of records when the API answers with an error status` |
| #10 filter change | Page number kept | `goes back to the first page when a filter changes` |
| #10 formats | Added only to the page; removed from the page; added only to `openapi.yaml` | `knows exactly the formats of the API contract` |
| #10 years | Order not checked; invalid years applied anyway | `explains years in the wrong order, marks both fields and applies nothing` |
| #10 reload | Address cleaned after loading; page lost on reload | `reloading page 2 of filtered results keeps the filters and the page` |
| #12 reload | Cart id only in memory; quantity not saved; a line lost | `the cart survives a reload and moving between pages` |

The new tests are the only ones that catch "error shown as an empty list" and "page number kept". The browser rows ran against a Vite dev server, where both tests pass without a change.

**Layers:** the two browser tests need a real reload with real storage and address. The other cases are in the emulated DOM.

**Traceability:** a script counted the rows again: 45 scenarios, and all 30 layer counts match. All 178 test names in the tables exist in the files they link to, and no link reference is unused. The remaining gap (#8, 100 records) is explained.

**Scope and security:** only owned paths changed, no production code, no secrets, no weakened assertion.

**Skill record:** complete, with evidence for each skill.

**Optional, not blocking:** export `FORMATS` from `state/query.ts` in a later change, so `pageFormats()` does not have to read the source. The helper throws if the list changes shape, so it cannot pass by comparing nothing.

**Skills invoked:** `code-review-and-quality`, `test-driven-development`, `documentation-and-adrs`.

---

# Task 48: Close the traceability gaps

**Priority:** LOW

[tag:phase-1] [tag:quality] [tag:frontend] [tag:S]

**Description:** The traceability matrix (Task 38) shows a test for each of the 45 v1 scenarios, but lists six details that no test checks. Test the five that carry a real risk, each at the lowest layer that can catch it, and explain why the sixth stays as it is. They are missing tests, not known bugs.

**Acceptance criteria:**
- [x] #8: the catalogue page shows its error state when the API answers with an error status such as 500.
- [x] #10: changing a filter from page 2 goes back to the first page, and reloading a page that has filters keeps them.
- [x] #10: applying a "from" year later than the "to" year in the form shows the error and does not change the list.
- [x] #10: the format options on the page are compared with the formats of the API contract, so a format added on one side only fails a test.
- [x] #12: the cart survives a browser reload with two records and a changed quantity.
- [x] #8, a page cut off at 100 records, stays a documented gap: the seed has 66 records, and the limit itself is tested in the query and the response. `docs/traceability.md` says so.
- [x] Each new or extended test fails when its rule is broken on purpose. Existing tests are extended where that is enough; a browser test is used only for what needs a browser.
- [x] `docs/traceability.md` is updated: the closed gaps are gone, and the new tests and counts are in the tables.

**Verification:**
- [x] `npm --prefix frontend test -- --coverage`, lint and typecheck of `frontend/` and `e2e/`, and the whole Playwright suite pass.
- [x] A test that finds a real bug stays red and is reported, not adapted.

**Dependencies:** 38, 47

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/src/**/*.test.ts`
- `e2e/tests/*.spec.ts`
- `docs/traceability.md`

**Estimated scope:** Small

---

## Handoff (ready for review)

Pull request: https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/67

Tests, documentation and one Gradle input; no production code changed. No new test found a bug.

| Gap | Test | Layer |
|---|---|---|
| #8 error status | New in `catalogue.dom.test.ts`: `shows an error instead of records when the API answers with an error status` | Unit, emulated DOM |
| #10 filter change on page 2 | New in `filters.dom.test.ts`: `goes back to the first page when a filter changes` | Unit, emulated DOM |
| #10 reload with filters | New in `filters.spec.ts`: `reloading page 2 of filtered results keeps the filters and the page` | UI: needs a real reload |
| #10 years in the wrong order | New in `filters.dom.test.ts`: `explains years in the wrong order, marks both fields and applies nothing` | Unit, emulated DOM |
| #10 formats | New in `filters.dom.test.ts`: `knows exactly the formats of the API contract`, `offers every format of the API contract and applies the chosen one` | Unit |
| #12 cart reload | `cart.spec.ts`, `the cart survives a reload and moving between pages`, extended to two records and a changed quantity | UI: needs a real reload |

**Files:** the four test files above, `frontend/test-support/formats.ts` (new), `app/build.gradle.kts` (one input), `docs/traceability.md` and this card.

**Results**

- Frontend: `npm test -- --coverage` 177 of 177 (172 before), 97.26% of lines. Lint and typecheck pass in `frontend/` and `e2e/`.
- Playwright: 15 of 15, against the image built from this branch (Compose project `t48`, since removed).
- `./gradlew build` was not run locally; CI runs it on the pull request.

**Rules broken on purpose** (12 temporary changes, all reverted). Each made the new or extended test fail:

- Error status: ignored by the API client; shown as an empty list.
- Filter change: keeps the page number.
- Formats: one added only to the page; one added only to `openapi.yaml`; one removed from the page.
- Years: order not checked; invalid years applied anyway.
- Reload: address cleaned after loading; cart id kept only in memory; quantities lost; a line lost. For these four the browser tests ran against a Vite dev server with the change; both pass there without one.

**Decisions**

- **The page's formats are read from the source of `state/query.ts`.** The list is not exported and production code was out of scope. A format added only to the page cannot be found through the form, which offers what the API sends. If the list or the contract changes shape, the helper throws instead of comparing nothing. Exporting `FORMATS` would be cleaner.
- **The table of scenarios per layer in `docs/traceability.md` did not change.** The new tests are in layers those scenarios already had. A script counted the rows again and checked that every test name in the document exists in its file.

**Gradle input** (added at the orchestrator's request): `frontendTest` in `app/build.gradle.kts` now declares `docs/openapi.yaml` as an input, because the format tests read it. Without it, a change to that file alone left the task up to date. `frontend/test-support/` and `vitest.config.ts` were already inputs.

- Run twice: the second run is `UP-TO-DATE`. After a temporary edit of `docs/openapi.yaml`, `test-support/formats.ts` or `vitest.config.ts`, it runs again (177 of 177 each time). The files were restored.
- `updateOpenApiBaseline` writes the same file. `./gradlew updateOpenApiBaseline :app:frontendTest` still passes.

**Remaining limit:** in that combined command the frontend tests run first, against the old baseline; the next run uses the new one. The opposite order is not possible: exporting the baseline needs the frontend build, which runs after the frontend tests. `mustRunAfter` was tried and failed the build.

**Skills used**

- `test-driven-development`: the code already existed, so each test was seen failing against a broken rule instead of before the code.
- `incremental-implementation`: frontend and browser tests were checked before the documentation was changed.
- `documentation-and-adrs`: `docs/traceability.md` checked against the test files. No ADR needed.

Skipped: `frontend-ui-engineering` and `fixing-accessibility`, because no page changed.
