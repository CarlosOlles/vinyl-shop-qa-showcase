# Task 97: Release v2.0.0

**Priority:** LOW

[tag:phase-4] [tag:human] [tag:docs] [tag:XS]

**Description:** Publish v2 with its changelog. The plan sees a finished v2 with a few simulated bugs as the moment to announce the project.

**Acceptance criteria:**
- [ ] After the owner's yes, the tag `v2.0.0` and its GitHub release point to a commit of `main` with a green `pr.yml` and a green nightly.
- [ ] The release notes come from `CHANGELOG.md` and link to the bug log.

**Verification:**
- [ ] From a clean clone at the tag, `docker compose up --build -d --wait` starts the shop, with its own project name and ports.

**Dependencies:** C10

**Parent:** None

**Children:** None

**Files likely touched:**
- The tag and the release on GitHub (only after the owner's yes)
- This card

**Estimated scope:** XS
