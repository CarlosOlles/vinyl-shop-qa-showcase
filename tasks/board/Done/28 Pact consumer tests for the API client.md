## Review report (round 2, reviewer): APPROVED

Reviewed commit `7d8cb2a` (PR #56). No open findings.

- **Round 1 finding, resolved:** the add-to-cart body now uses the key `recordId`. I replayed the committed pact with pact-jvm 4.7.7 against the real app and a fresh PostgreSQL: 14 of 14, and the add request sent `"recordId":1`.
- **The choice of the key over `dataType`** is the better one: the pact-jvm 4.7.7 README documents it ("You can also just use the key instead of an expression").
- **Guard:** I put `${recordId}` back in the body and `typecheck` failed (TS2345). Reverted.
- **Deterministic output:** two regenerations gave the same bytes as the committed file (SHA-256 `8ea6f53f...`).
- **Texts corrected:** the comments in `pact-setup.ts` and the round 1 handoff now match the behaviour.
- **Scope:** only owned paths changed. Skill record present, with evidence.

**Tests run:** `test:pact` 14 of 14, `npm test` 136 of 136, `lint` and `typecheck` clean. Full `./gradlew build` and API smoke are left to `pr-gate`.

**For Task 29 (FYI):** set `pact_do_not_track=true`; with it, the replay log shows no contact with Google Analytics. The stale "(passes when there are none)" in `CLAUDE.md` goes to Task 29, not Task 30 as the handoff says.

**Skills invoked:** source-driven-development, test-driven-development; code-review-and-quality preloaded.

## Review report (round 1, reviewer): CHANGES_REQUESTED

Reviewed commit `05cfcb4` (PR #56). One blocking finding; everything else holds.

### Required

**1. The provider cannot verify the add-to-cart interaction: pact-jvm sends the record id as a string.**
`frontend/src/api/cart.pact.test.ts`, `addCartItem`: `injected('${recordId}', recordId)`.

- What happens: the committed pact was replayed with pact-jvm 4.7.7 (the version in `gradle/libs.versions.toml`) against the real app built from this branch, on a fresh PostgreSQL. 13 of 14 interactions pass. `a request to add a record to a cart` fails: expected 200, got 400. The request pact-jvm sent was `{"quantity":2,"recordId":"1"}`, although the state returned `recordId` as a Java `Long`.
- Cause: the generator for `$.recordId` has no `dataType`, so pact-jvm uses `RAW`, and an expression with `${...}` is then rendered as text. The API rejects a string id on purpose (`allow-coercion-of-scalars: false`). Nothing a Task 29 state returns can change this, so the fix belongs in the consumer.
- Fix: either change below was tried in the test, regenerated through Pact JS and replayed. Both keep the consumer suite at 14 of 14, change one line of the pact, and give 14 of 14 on pact-jvm.
  - `dataType: 'INTEGER'` next to the expression, for a number in a body. It states the intent, so it is the suggested one. Pact JS does not type or document this member, so say so in a comment.
  - The expression `recordId` without `${}`, which pact-jvm looks up and returns as it is.
- Also correct the text that the failure disproves: the doc comment of `injected()`, and the handoff sentence saying `recordId` only has to be a number in the state's map.

### Answer on `injected()` (equality matcher plus ProviderState generator)

The combination is sound. `equality` and the `ProviderState` generator are both read from the V4 file by pact-jvm, and matching rules on a request are not applied when the provider is verified. All six injected paths resolve to server-generated ids on the real app; five of those interactions pass as committed, and the add request passes once its body is fixed. Only the missing number type in the body is wrong.

### Checked, no finding

- **Acceptance criteria:** every listed interaction is present, plus a sold-out record. Prices use the required regex, states are plain English, suites are separate, headers are there.
- **Deterministic output:** the pact is byte-identical after a regeneration (SHA-256 `9588f8a2...`).
- **Tests can fail:** `POST` for `PUT` and `/item` for `/items` in `cart.ts` each failed exactly the matching test. Reverted.
- **Scope and dependencies:** only owned paths changed. All new lockfile entries come from registry.npmjs.org with permissive licences; `npm audit` reports 0.
- **Skill record:** present, with evidence. The `injected()` gap was declared openly as unverified.

### For Task 29 (FYI)

- The other states work as the handoff table describes.
- pact-jvm tries to reach `www.google-analytics.com` during verification. Its documented opt-out is `pact_do_not_track` (not tried here); consider it, as the Pact JS analytics were switched off too.

### Tests run

- `npm --prefix frontend run test:pact`: 14 of 14. `npm --prefix frontend test`: 136 of 136. `lint` and `typecheck`: clean.
- pact-jvm 4.7.7 replay (temporary project outside the repository): 13 of 14 on the committed pact, 14 of 14 with either fix.
- Not run locally: full `./gradlew build` and API smoke; `pr-gate` was green on `05cfcb4`.

**Skills invoked:** test-driven-development, source-driven-development, api-and-interface-design; code-review-and-quality preloaded.

---

# Task 28: Pact consumer tests for the API client

**Priority:** MEDIUM

[tag:phase-1] [tag:contract] [tag:M]

**Description:** Consumer-driven contracts from the frontend side (Pact JS + Vitest): each API client function declares the interactions it relies on, and the generated pact is committed to `frontend/pacts/` (D11) so the provider can verify it from a clean checkout and contract changes show up in PR diffs.

**Acceptance criteria:**
- [x] Interactions: paginated catalogue, filtered catalogue, search, facets, record detail, missing record (404), invalid filters (400), cart create/get/add/change/remove, unknown cart (404).
- [x] Matchers on type and format (not exact values); prices use a regex matcher for a decimal string with exactly two decimals (`^\d+\.\d{2}$`), because the frontend relies on that format and the OpenAPI type (`string`) cannot express it; provider states named in plain English (e.g. "a record with stock 0 exists").
- [x] Cart ids in request paths use provider-state injected values (`fromProviderState`), because cart UUIDs are generated by the server (Task 21) and the provider cannot create a cart with an id chosen by the consumer.
- [x] Pact tests live in `src/**/*.pact.test.ts` and run only with `npm run test:pact`, never with `npm test` (Task 06).
- [x] The generated pact is committed in `frontend/pacts/`; regenerating it with no code change produces no diff (deterministic output).
- [x] Each test file has a TSDoc header per the documentation standard.

**Verification:**
- [x] Tests pass: `npm --prefix frontend run test:pact`
- [x] `git status frontend/pacts` is clean right after a second run.

**Dependencies:** 24, 25, 26, 27, C4

**Parent:** None

**Children:** None

**Files likely touched:**
- `frontend/package.json`
- `frontend/src/api/records.pact.test.ts`
- `frontend/src/api/cart.pact.test.ts`
- `frontend/src/api/pact-setup.ts`
- `frontend/pacts/*.json`

**Estimated scope:** Medium

## Handoff (round 1, backlog-worker)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/56 (branch `test/28-pact-consumer`)

**Summary:** 14 Pact interactions cover every function of the API client; the contract is `frontend/pacts/vinyl-shop-frontend-vinyl-shop-api.json`. Every item in the acceptance criteria has its interaction, plus one for a sold-out record.

**Files changed (under `frontend/`):** `src/api/records.pact.test.ts`, `src/api/cart.pact.test.ts`, `src/api/pact-setup.ts`, `src/api/pact-global-setup.ts`, `vitest.config.ts`, `package.json`, `package-lock.json`, `pacts/`.

**Tests:**
- `npm --prefix frontend run test:pact`: 14 passed of 14. `npm --prefix frontend test`: 136 of 136, and it leaves `pacts/` untouched. `run lint`, `run typecheck` and `run build`: clean. `npm audit`: 0 vulnerabilities.
- `git status frontend/pacts` is clean after a second run on the committed file. A run in a `node:24.24.0-slim` container (Linux, `npm ci` from the lockfile) wrote the same bytes as Windows.
- Red: the client already existed, so the tests passed when first written. To prove they can fail, seven faults were put in the client one at a time (three wrong paths, `POST` for `PUT`, a quantity sent as a string, a dropped `yearTo`, another error content type). Each one failed the suite; all were reverted.
- A stale interaction written into the file by hand was gone after the next run.
- Not run locally: `./gradlew build` and the API smoke tests; the PR pipeline runs them.

**Decisions to check in review:**
- `fromProviderState` on its own matches by type, and on a path that accepts any path: a probe calling `/totally/wrong` passed. `injectedPath()` and `injectedValue()` in `pact-setup.ts` keep its generator and swap the matcher for equality. The docs do not describe this combination; the generated JSON holds both parts and the mock server enforces it. It was replayed with pact-jvm in round 2.
- Record ids are injected too: the database generates them, as it does cart ids.
- The unknown cart and the unknown record use fixed ids, because the provider has nothing to create for them.
- Error bodies cover only `title` and `detail`, the members the client reads. `GlobalExceptionHandlerTest` pins the others.
- `--passWithNoTests` is gone from `test:pact`: a wrong file pattern would otherwise pass without testing anything.
- `@pact-foundation/pact` is 17.1.4 with `pact-core` 20.2.0. Newer releases were 0 to 4 days old on the day of this task, so they were left out.
- `scarfSettings.enabled: false` in `package.json` is the opt-out the Pact README documents for its install analytics.

**For Task 29 (provider):**
- Provider name `vinyl-shop-api`, consumer `vinyl-shop-frontend`, Pact specification V4.
- No state has parameters. The values below are what the state method must return in its map; `recordId` must be a number (a `Long`), not a string: the add request puts the value in its JSON body with the type the state returned.

| State | Returns |
|---|---|
| `the catalogue has more than one page of records` | nothing (more than 20 records: the request uses the default size) |
| `the catalogue has records` | nothing |
| `a Jazz LP from 1959 on the label Columbia exists` | nothing |
| `a record by Miles Davis exists` | nothing |
| `a record exists` | `recordId` |
| `a record with stock 0 exists` | `recordId` |
| `no record has the id 999999999` | nothing |
| `an empty cart exists` | `cartId` |
| `a cart with one record in it exists` | `cartId`, `recordId` |
| `no cart has the id 00000000-0000-4000-8000-000000000000` | nothing |

- The add request has two states, `an empty cart exists` and `a record exists`; it needs the values of both.
- `a cart with one record in it exists` must hold exactly one record: the remove interaction expects `items: []` afterwards.
- Two interactions have no state: create cart, and the inverted year range.
- Sources: [matchers](https://github.com/pact-foundation/pact-js/blob/master/docs/matching.md), [returning values from pact-jvm states](https://docs.pact.io/implementation_guides/jvm/provider/junit).

**Skills used:**
- test-driven-development: each test was shown to fail through the seven faults above.
- incremental-implementation: a probe of the injected path first, then the catalogue, then the cart, with a run after each.
- source-driven-development: Pact JS matchers and consumer docs, pact-jvm state docs, and Vitest `globalSetup` and `fileParallelism` read before use.
- api-and-interface-design: decided what belongs in the contract (only what the client reads) and the state names.

**Documentation:** the Pact section of `docs/test-strategy.md` is still accurate, so it is unchanged.

**Remaining:**
- `CLAUDE.md` (owned by Task 30) says `test:pact` "passes when there are none"; that is no longer true and the words should go.
- The contract records the versions of Pact JS and its Rust core, so a Pact upgrade must regenerate and commit it.
- A failed or filtered `test:pact` run leaves an incomplete contract in the working tree; run the whole suite again before committing.

## Handoff (round 2, backlog-worker)

**Finding 1, fixed:** the add-to-cart body now names the state value by its key, `recordId`, instead of the expression `${recordId}`. One line of the contract changed.

- **Why the key and not `dataType: 'INTEGER'`** (the reviewer's suggestion; both work): the pact-jvm documentation describes the key form, with a numeric id as its example ([Having values injected from provider state callbacks](https://github.com/pact-foundation/pact-jvm/blob/4_7_7/consumer/README.md#having-values-injected-from-provider-state-callbacks)). I found no mention of `dataType` in that page, the Pact JS matcher docs or the V4 specification.
- **Other injected values:** the remaining five are paths, which are text, so `${name}` is right for them.
- **Guard:** `injected()` is now two functions. `injectedPath()` takes an expression; `injectedValue()` accepts only the names `cartId` and `recordId`, so writing `${recordId}` in a body no longer compiles. The consumer suite cannot notice this fault at run time; the provider verification (Task 29) does.
- The comment in `pact-setup.ts` and the round 1 handoff are corrected.

**Files changed:** `frontend/src/api/pact-setup.ts`, `cart.pact.test.ts`, `records.pact.test.ts`, the contract, this card.

**Tests:**
- pact-jvm 4.7.7 replay against the app jar the reviewer built from this branch, on a fresh PostgreSQL (the reviewer's temporary project, outside the repository). Before the fix: 13 of 14, the add request sent `"recordId":"1"` and got 400. After: 14 of 14, it sent `"recordId":1`.
- `npm --prefix frontend run test:pact`: 14 of 14, and the contract is identical after a second run. `npm --prefix frontend test`: 136 of 136. `run lint`, `run typecheck` and `run build`: clean.
- Not run locally: `./gradlew build` and the API smoke tests; the PR pipeline runs them.

**For Task 29:** the replay ran with the environment variable `pact_do_not_track=true`; the log then shows no attempt to reach Google Analytics, which the reviewer's log does.

**Skills used:**
- debugging-and-error-recovery: the 400 was reproduced with the committed contract before anything changed, and traced to how pact-jvm's `ProviderStateGenerator` handles an expression.
- source-driven-development: the fix was chosen from the pact-jvm 4.7.7 documentation and source.
- test-driven-development: the replay failed on the old contract and passed on the new one.

**Documentation:** no change needed outside this card and the code comments.
