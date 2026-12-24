# Task 70: Missing backend tests found by the skills

**Priority:** LOW

[tag:phase-3] [tag:test] [tag:api] [tag:S]

**Description:** Three cases that work today and that no test protects at the right layer. From `story-to-test-cases-1`, `story-to-test-cases-5` and `write-tests-5` in `docs/ai-in-qa.md`, accepted by the owner at C7 on 2026-12-24.

**Acceptance criteria:**
- [ ] Unit: a record with stock 0 can be added to a cart (story #12: stock is not checked in v1).
- [ ] Slice (`@WebMvcTest`): `GET /api/records?size=1` is accepted, and the service receives 1 (story #8).
- [ ] Service, with committed transactions: adding, changing and removing in one cart leaves another cart with the same record as it was (story #12). Today only a nightly API test catches this.
- [ ] Each test was seen failing with the shop broken for a moment, and the card records the change and the message. The code of the shop does not change.
- [ ] `docs/traceability.md` has the new tests and the right totals.

**Verification:**
- [ ] `./gradlew :app:test` and `node .github/scripts/traceability-check.mjs` pass, and `pr-gate` is green.

**Dependencies:** 17, 22, 54

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/src/test/java/.../service/CartServiceTest.java` or `domain/CartTest.java`
- `app/src/test/java/.../controller/RecordControllerTest.java`
- `app/src/test/java/.../service/CartServiceIntegrationTest.java`
- `docs/traceability.md` (stories #8 and #12)

**Estimated scope:** S

**Notes:**
- The cases are accepted, so the skill `write-tests` can write them.
- The case of `size=1` is also the trial of `write-tests` at C7. That trial is thrown away, so the test is still needed here.
