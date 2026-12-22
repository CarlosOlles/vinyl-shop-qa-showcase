# Task 45: Cart is never served from the browser cache

**Priority:** HIGH

**Issue:** #12

[tag:phase-1] [tag:api] [tag:bug] [tag:XS]

**Description:** Bug found at checkpoint C4. When the browser's Back button reloads a page after a cart change, the page can show the old cart: old quantity, old total and old header count (€120.90 shown, €145.80 in the API). The saved cart is right and a reload corrects the page. Cause: `GET /api/carts/{id}` is answered without `Cache-Control`, so the browser may reuse the stored response. The owner decided on 2026-12-22 to fix it before signing off C4.

**Acceptance criteria:**
- [x] Every `/api/carts` response, errors included, is sent with `Cache-Control: no-store`. A test at the lowest layer that can catch it is written first and seen failing.
- [x] Catalogue and record responses keep their current caching headers.
- [x] After a cart change, Back with a page reload shows the current lines, total and header count, on the cart page and on the catalogue.
- [x] The rule is documented in `docs/api-conventions.md`. If the header belongs in the OpenAPI contract, `docs/openapi.yaml` is updated on purpose; if not, the card says why.
- [x] Task 32 lists the case "Back after a cart change shows the current cart".

**Verification:**
- [x] `./gradlew build` passes.
- [x] Browser check against the Compose stack: the C4 steps fail before the fix and pass after it.

**Dependencies:** 22, 27

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../controller/` (cart slice) and its tests
- `docs/api-conventions.md`
- `docs/openapi.yaml` (only if the header becomes part of the contract)
- `tasks/board/TODO/32 Playwright regression cases.md`

**Estimated scope:** XS

---

## Handoff (worker, round 1, 2026-12-22)

**Summary:** `CartNoStoreFilter` sends `Cache-Control: no-store` with every answer under `/api/carts`. The cause named at C4 was confirmed: on Back the browser took `GET /api/carts/{id}` from its cache.

**Files changed**
- `app/src/main/java/.../controller/CartNoStoreFilter.java` (new)
- `app/src/test/java/.../controller/CartControllerTest.java`, `RecordControllerTest.java`
- `docs/api-conventions.md` (new section 9), `app/README.md`
- `tasks/board/TODO/32 Playwright regression cases.md` (one new case), this card

**Decisions**
- A servlet filter, not code in `CartController` or the exception handler: Spring MVC answers an unknown path, a 405 and a 415 before it reaches the controller, and "errors included" covers them.
- `no-store`, not `no-cache`: `no-cache` lets the browser reuse a stored answer on Back ([MDN](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cache-Control#no-cache)).
- **Not in `docs/openapi.yaml`:** no client reads the header, and it would be repeated on every documented response while 405, 415 and 500, which are not documented, would still be missing. `openApiCheck` passes with the baseline unchanged.

**Tests**
- Red first: the 11 cases of `everyResponseTellsTheBrowserNotToStoreIt` (201, 200 on the other four operations, 400, 404 twice, 405, 415, 500) all failed because the header was missing. Green with the filter.
- `catalogueResponsesHaveNoCacheControl` (list, detail, facets) is a guard: it passed before the fix too, once a wrong stub in its first version was corrected.
- `./gradlew build`: successful; 343 JUnit tests in `:app` (`test`, `openApiDiff`, `openApiExport`), 0 failed, 0 skipped. Only documentation changed after it.
- `./gradlew :api-tests:apiSmokeTest` against the rebuilt stack: successful.
- `curl` against the stack: `no-store` on 201, 200, 400, 404, 405 and 415 of the cart; no `Cache-Control` on the list, detail and facets.

**Browser check** (Compose stack, desktop app's built-in browser; buttons and links clicked by page script, Back by the browser tool; navigation type `back_forward`, so the page was reloaded). Cart: 1 × Kind of Blue and 3 × Bitches Brew; open Kind of Blue, add it again, Back.

| Page after Back | Before the fix | After the fix |
|---|---|---|
| Cart | quantity 1, €120.90, "Cart (4)"; API €145.80; cart request from `cache`, 0 bytes | quantity 2, €145.80, "Cart (5)", same as the API; request from the server |
| Catalogue header | "Cart (5)" with 6 in the API; from `cache` | "Cart (6)", same as the API; from the server. List and facets still from `cache` |

**Not checked:** other browsers, and a page restored from the back/forward cache (covered by the existing `pageshow` handlers, not changed).

**Skills used**
- test-driven-development: the header test was seen failing before the filter existed.
- debugging-and-error-recovery: both symptoms reproduced and traced to the cached request before any change, then repeated after it.
- source-driven-development: `@FilterRegistration` checked in the Spring Boot API docs, `no-store` against `no-cache` on MDN.
- api-and-interface-design: one rule for the whole path, and the decision on the OpenAPI contract.
- incremental-implementation: test, filter, docs, each checked in turn.
- anthropic-skills:built-in-browser: the browser check.

**Documentation:** listed above; no new command, so `CLAUDE.md` is unchanged.

**Remaining issues:** none known. C4 can repeat its Back check once this lands. The local stack was stopped with `docker compose down`; its volume is kept and holds three empty test carts and the cart used in the browser.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/55

---

## Review (round 1, 2026-12-22)

**Result:** APPROVED. No blocking findings. Reviewed at `619b1f6`.

**Fix and design**
- A filter is the simplest option that covers errors. A header set in `CartController` is missing on unknown paths, 405 and 415, and an MVC interceptor only runs once a handler is found. One small class, no new dependency, no new pattern to maintain per endpoint.
- URL matching, checked with `curl` on the Compose stack. With `no-store`: `/api/carts` (201, 405, OPTIONS), `/api/carts/`, a cart (200, HEAD), 400, 404, 406, 415, and the odd spellings `/api/./carts`, `/api//carts`, `/api/%63arts`, `/api/carts;x=1`. Without it: `/api/cartsx`, `/api/nothing`, records list, detail and facets, the pages, `/actuator/health`.
- `docs/openapi.yaml` unchanged: justified. No client reads the header, the contract check passes, and `CartControllerTest` guards the rule for the undocumented answers too.
- Security: less cart data kept in the browser, no new input, no secrets in the diff. Performance: one header per cart request.

**Tests**
- `./gradlew build --rerun-tasks`: successful; `:app` 343 tests, 0 failed, 0 skipped.
- `./gradlew :api-tests:apiSmokeTest` against the rebuilt stack: 5 of 5.
- Mutations in a scratch clone, all caught: pattern widened to `/api/*` (3 failures, the catalogue guard), pattern narrowed to `/api/carts` (9), `no-cache` instead of `no-store` (11), filter not registered (11, which also confirms the red state in the handoff).

**Browser check** (Compose stack, desktop app's built-in browser; page reloaded on Back: navigation type `back_forward`, page state gone)
- Cart page: 3 × Kind of Blue, €170.70, "Cart (6)"; record added on its page; after Back 4, €195.60, "Cart (7)", same as the API, cart request from the server.
- Catalogue: "Cart (7)"; record added; after Back "Cart (8)", same as the API. In that same load the list and facets came from `cache`, so this browser does reuse stored answers on Back.
- Not repeated: the browser failure before the fix (taken from the handoff). Not checked: other browsers.

**Skill record:** present, with evidence, and it covers the change type. The Spring Boot and MDN pages cited in the code were read and support it.

**Findings**
- FYI: `/api/carts/a%2Fb` (encoded slash) gets a 400 without the header, because it is rejected before the filter runs. The frontend never sends such a path and there is no cart in the answer. No action needed.

**Skills used:** code-review-and-quality, test-driven-development, security-and-hardening, api-and-interface-design, source-driven-development, anthropic-skills:built-in-browser.
