# Task 67: Special characters in search and filters

**Priority:** LOW

[tag:phase-3] [tag:bug] [tag:api] [tag:S]

**Description:** Two bugs found while the skill `explore-feature` was evaluated (Task 61). Both break section 6 of `docs/api-conventions.md`, and were repeated by hand against the Compose stack on 2026-12-24.

1. **A null character gives a server error.** `GET /api/records?label=%00` answers 500, and so do `style=%00`, `q=%00` and values that contain it (`label=Blue%00Note`). On the page, `/?style=%00` shows "The server could not complete the request. Please try again later.", and "Try again" gives the same error every time. The rule says that a `label` or `style` that is not in the catalogue "simply matches nothing (200, empty page)". Cause, from the log: PostgreSQL refuses the character (`invalid byte sequence for encoding "UTF8": 0x00`).
2. **Two full-width characters work as wildcards.** `q=％` (`%EF%BC%85`) and `q=＿` (`%EF%BC%BF`) find all 66 records. The rule says that "every character matches itself", and `q=%25` correctly finds one. Cause: `SearchTermNormaliser.containsPattern` escapes the wildcards before `unaccent` runs in the query, and PostgreSQL's `unaccent` turns the full-width characters into plain `%` and `_`.

A shopper reaches the first one only with an edited or broken address, but any client can cause server errors with it.

**Acceptance criteria:**
- [ ] A null character in `q`, `label` or `style` never gives a 500. The answer is 200 with an empty page, as section 6 says.
- [ ] `％` and `＿` in `q` find only the records that contain them, or their plain form if the search treats both as the same character. `docs/api-conventions.md` says which.
- [ ] Each bug has a test at the lowest layer that can catch it, seen failing before the fix.
- [ ] The rest of the search does not change: accents, case, `%`, `_`, `'` and `/`.

**Verification:**
- [ ] The addresses above give the expected result against the Compose stack.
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
