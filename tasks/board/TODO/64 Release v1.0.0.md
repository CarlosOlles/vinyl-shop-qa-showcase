# Task 64: Release v1.0.0

**Priority:** LOW

[tag:phase-2] [tag:docs] [tag:human] [tag:S]

**Description:** The first version of the shop is complete, tested and deployed. The plan (section 8) asks for tagged releases with a changelog, and later versions with injected bugs need a clean starting point to compare with.

**Acceptance criteria:**
- [ ] `CHANGELOG.md` describes v1 for a reader: what the shop does and what the test setup covers.
- [ ] The tag `v1.0.0` and its GitHub release are on the commit that is deployed, created only after the owner agrees.
- [ ] How to make the next release is written down.

**Verification:**
- [ ] The release page is public and links to the changelog.
- [ ] The commit of the tag is the one `/actuator/info` returned that day, or differs from it only in documents.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `CHANGELOG.md` (new)
- `docs/deployment.md`

**Estimated scope:** Small
