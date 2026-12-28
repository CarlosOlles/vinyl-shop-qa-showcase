# Task 132: Release v3.0.0

**Priority:** LOW

[tag:phase-5] [tag:human] [tag:docs] [tag:XS]

**Description:** Publish v3 with its changelog.

**Acceptance criteria:**
- [ ] After the owner's yes, the tag `v3.0.0` and its GitHub release point to a commit of `main` with a green `pr.yml` and a green nightly.
- [ ] The release notes come from `CHANGELOG.md` and link to the bug log.

**Verification:**
- [ ] From a clean clone at the tag, `docker compose up --build -d --wait` starts the shop, with its own project name and ports.

**Dependencies:** C13

**Parent:** None

**Children:** None

**Files likely touched:**
- The tag and the release on GitHub (only after the owner's yes)
- This card

**Estimated scope:** XS
