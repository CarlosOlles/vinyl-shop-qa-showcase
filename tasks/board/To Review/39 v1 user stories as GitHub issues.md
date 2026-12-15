# Task 39: v1 user stories as GitHub issues

**Priority:** HIGH

[tag:phase-0] [tag:human] [tag:product] [tag:M]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), but the v1 stories do not exist yet. Write them as GitHub issues from the user story template, so the feature tasks, the tests (comments cite "the acceptance criterion in issue #n") and the traceability matrix (Task 38) all point to one source. Creating issues on the public repo is outward-facing: the owner reviews the drafts before they are created.

**Acceptance criteria:**
- [ ] One issue per v1 feature, from the user story template (Task 11): catalogue with pagination, record detail, combinable filters (with the filter options from the facets endpoint), free-text search, cart.
- [ ] Gherkin scenarios cover the agreed behaviour and its edge cases: default and maximum page size, invalid page/size → error; missing record → not found; year range inclusive on both bounds, `yearFrom > yearTo` → error, filters combined with no results; search ignores case, accents and extra spaces, special characters (`AC/DC`, `'`, `%`) are matched literally, **an empty or blank search returns the whole catalogue** (D9), no results → empty state; adding a record already in the cart increments its quantity, quantity ≥ 1, total = Σ price × quantity, the cart survives a reload. Stock is not checked in v1 (v2).
- [ ] Each issue has the "test layers" field filled in (proposed lowest layer per scenario), the labels `user-story` and `v1`, and is added to the GitHub Projects board.
- [ ] Feature cards 16–27 get an `**Issue:** #n` line under their priority, and this index's task list stays unchanged.
- [ ] The owner approves the drafts before they are created.

**Verification:**
- [ ] `gh issue list --label user-story --label v1` lists five issues.
- [ ] Manual check: every scenario in the issues maps to at least one task's acceptance criteria.

**Dependencies:** 11, 14a

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues and Projects board
- `tasks/board/TODO/16 …` to `27 …` (the `**Issue:**` line only)

**Estimated scope:** Medium
