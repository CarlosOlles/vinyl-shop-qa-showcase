# Task 80: Release v1.0.0

**Priority:** LOW

[tag:phase-4] [tag:human] [tag:docs] [tag:XS]

**Description:** The plan asks for tagged releases with a changelog (section 8), and there is none. Tag v1 before v2 changes the shop, so that anybody can still see and run the simple version.

**Acceptance criteria:**
- [ ] `CHANGELOG.md` exists and describes v1 for a reader who does not know the project.
- [ ] After the owner's yes, the tag `v1.0.0` and its GitHub release point to a commit of `main` with a green `pr.yml`, from before the first change of behaviour of v2.
- [ ] The README links to the release.

**Verification:**
- [ ] From a clean clone at the tag, `docker compose up --build -d --wait` starts the shop, with its own project name and ports.
- [ ] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `CHANGELOG.md`, `README.md`
- The tag and the release on GitHub (only after the owner's yes)

**Estimated scope:** XS

**Notes:**
- Merge it before 81 and 83, or tag the last commit before them.
