# Task 67: Special characters in search and filters

**Priority:** LOW

[tag:phase-3] [tag:bug] [tag:api] [tag:S]

**Description:** Two bugs found while the skill `explore-feature` was evaluated (Task 61). Both break section 6 of `docs/api-conventions.md`, and were repeated by hand against the Compose stack on 2026-12-24.

1. **A null character gives a server error.** `GET /api/records?label=%00` answers 500, and so do `style=%00`, `q=%00` and values that contain it (`label=Blue%00Note`). On the page, `/?style=%00` shows "The server could not complete the request. Please try again later.", and "Try again" gives the same error every time. The rule says that a `label` or `style` that is not in the catalogue "simply matches nothing (200, empty page)". Cause, from the log: PostgreSQL refuses the character (`invalid byte sequence for encoding "UTF8": 0x00`).
2. **Two full-width characters work as wildcards.** `q=％` (`%EF%BC%85`) and `q=＿` (`%EF%BC%BF`) find all 66 records. The rule says that "every character matches itself", and `q=%25` correctly finds one. Cause: `SearchTermNormaliser.containsPattern` escapes the wildcards before `unaccent` runs in the query, and PostgreSQL's `unaccent` turns the full-width characters into plain `%` and `_`.

A shopper reaches the first one only with an edited or broken address, but any client can cause server errors with it.

**Acceptance criteria:**
- [x] A null character in `q`, `label` or `style` never gives a 500. The answer is 200 with an empty page, as section 6 says.
- [x] `％` and `＿` in `q` find only the records that contain them, or their plain form if the search treats both as the same character. `docs/api-conventions.md` says which.
- [x] Each bug has a test at the lowest layer that can catch it, seen failing before the fix.
- [x] The rest of the search does not change: accents, case, `%`, `_`, `'` and `/`.

**Verification:**
- [x] The addresses above give the expected result against the Compose stack.
- [ ] `./gradlew build` passes, and `pr-gate` is green.

**Dependencies:** 20

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../domain/SearchTermNormaliser.java`, the record repository and their tests
- `docs/api-conventions.md`, `docs/traceability.md`

**Estimated scope:** S

**Notes:**
- The proposals are `explore-feature-1` and `explore-feature-3` in `docs/ai-in-qa.md`. The owner accepted both at C7 on 2026-12-24, with LOW priority and an empty page for the null character.
- The error appears only in the real database, so a controller test with a mocked service would pass.

## Handoff (round 1)

**Summary**
- Null character: `RecordSpecifications` answers a `q`, `label` or `style` that contains U+0000 with an always-false predicate, so the value never reaches PostgreSQL. 200 with an empty page, as the owner decided on 2026-12-24.
- Wildcards: the search is now a literal substring search (`position(... in ...) > 0`, through JPA's `locate`) on the same `lower(unaccent(...))` of both sides, instead of `LIKE`. With no pattern there is nothing to escape, so what `unaccent` folds after Java cannot become a wildcard. `％` and `%` count as the same character, and so do `＿` and `_`.

**Decisions**
- Not only `％` and `＿`: `unaccent` also folds `﹪` to `%`, and `＼`, `﹨` and `∖` to the backslash, the escape character of `LIKE`. Dropping `LIKE` covers them all; a list of characters to escape in Java would have to follow the rules of `unaccent`.
- `SearchTermNormaliser.containsPattern` and `LIKE_ESCAPE` had no use left and are removed, with their unit tests `containsPatternEscapesTheWildcards` (8 rows) and `escapeCharacterIsABackslash`. What they protected (`%`, `_` and the backslash match themselves) is still checked against PostgreSQL by `percentMatchesLiterally`, `underscoreMatchesLiterally` and `backslashMatchesLiterally`, whose assertions did not change. Story #11 therefore has one scenario fewer with a unit test (5 to 4) in `docs/traceability.md`.

**Tests** (slice, the lowest layer that has the real `unaccent` and the real refusal of U+0000), all 9 cases seen failing before the fix:
- `RecordSearchTest`: `nullCharacterMatchesNothing` (2 rows), `fullWidthPercentMatchesLiterally`, `fullWidthUnderscoreMatchesLiterally`, `fullWidthBackslashMatchesLiterally`.
- `RecordFilterTest`: `nullCharacterMatchesNothing` (4 rows).

**Results**
- `./gradlew build :app:pitest :app:jacocoTestCoverageVerification`: successful; `:app:test` 358 passed, 0 skipped; 65 of 73 mutants killed (89%). Only a comment in `RecordSearchTest` changed after it, compiled again.
- Compose stack (own project `t67`): `label`, `style` and `q` with `%00`, `label=Blue%00Note` and `q=nir%00vana` answer 200 with 0 records; `q=％` finds only `100% Colombian`, `q=＿` nothing (no seed record has either form); accents, case, `%`, `_`, `'` and `/` as before. The page `/?style=%00` was not opened in a browser, only the API answer behind it.
- `apiRegressionTest` against that stack: 39 passed. `traceability-check.mjs`: passes.

**Files changed:** `SearchTermNormaliser`, `RecordSpecifications`, `SearchTermNormaliserTest`, `RecordSearchTest`, `RecordFilterTest`, `docs/api-conventions.md` (section 6), `docs/traceability.md` (one row and the count of #11), this card.

**Skills used**
- `test-driven-development`: the 9 cases written and seen failing before the fix.
- `write-tests`: wrote 8 of them from the accepted cases, and found the other characters that `unaccent` folds.
- `incremental-implementation`: tests, fix, then documents, with the search and filter tests run after the fix and the full build at the end.
- `debugging-and-error-recovery`: fixed the cause (folding after escaping), not the two characters.

**Remaining issues:** none known.

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/105 (the last box above waits for its `pr-gate`)
