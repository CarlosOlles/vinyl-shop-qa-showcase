# Task 20: Accent- and case-insensitive search

**Priority:** MEDIUM

**Issue:** #11

[tag:phase-1] [tag:backend] [tag:M]

**Description:** Free-text search over title and artist that ignores case and accents, combinable with filters. Uses PostgreSQL `unaccent` (enabled in `V1__baseline.sql`, Task 04), which is why integration tests need a real Postgres (ADR 0001).

**Acceptance criteria:**
- [ ] `q` parameter searches title and artist; `unaccent` and case folding are applied to both the column and the term.
- [ ] Search-term normaliser (trim, collapse spaces, escape `%`/`_` so they match literally) with unit tests.
- [ ] An empty or blank `q` returns the whole catalogue, still combinable with filters and pagination (D9).
- [ ] Integration tests: `camaron` = `Camarón`, upper case, extra spaces, `AC/DC`, `'`, `%`, no results, empty and blank query.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

**Dependencies:** 19

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../domain/SearchTermNormaliser.java`
- `app/src/main/java/.../repository/RecordSpecifications.java`
- `app/src/test/java/.../domain/SearchTermNormaliserTest.java`
- `app/src/test/java/.../repository/RecordSearchTest.java`

**Estimated scope:** Medium
