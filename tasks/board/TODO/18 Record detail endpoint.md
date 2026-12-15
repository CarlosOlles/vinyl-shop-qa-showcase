# Task 18: Record detail endpoint

**Priority:** MEDIUM

**Issue:** #9

[tag:phase-1] [tag:backend] [tag:S]

**Description:** `GET /api/records/{id}` returns every field of a record; a missing record returns 404 in the common error format.

**Acceptance criteria:**
- [ ] Detail DTO with artist, title, year, label, style, format, price, stock.
- [ ] Missing id → 404 Problem Details; malformed id → 400.
- [ ] `@WebMvcTest` for 200, 404 and 400.

**Verification:**
- [ ] Tests pass: `./gradlew :app:test`

**Dependencies:** 17

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/main/java/.../controller/RecordController.java`
- `app/src/main/java/.../controller/dto/RecordDetailDto.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`

**Estimated scope:** Small
