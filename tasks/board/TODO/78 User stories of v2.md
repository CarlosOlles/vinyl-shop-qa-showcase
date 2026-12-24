# Task 78: User stories of v2

**Priority:** HIGH

[tag:phase-4] [tag:human] [tag:product] [tag:S]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), and v2 has none. Write three: sorting the catalogue, stock control and discount codes. The issues are public, so the owner approves the drafts before they are created.

**Acceptance criteria:**
- [ ] Three drafts in this card, from the user story template, with the edge cases and the proposed test layer of each scenario. The skill `story-to-test-cases` is run on each one, and the card says which of its cases were taken.
- [ ] The drafts follow the owner's answers to the open questions of Phase 4 in `tasks/plan.md`.
- [ ] After the owner's yes, the issues exist with the labels `user-story`, `enhancement` and `v2` and are on the Projects board. The feature cards of Phase 4 have their `**Issue:** #n` line.
- [ ] The owner has decided whether stories #8 and #12 of v1, still open, are closed.

**Verification:**
- [ ] `gh issue list --label user-story --label v2` lists three issues.
- [ ] Every scenario maps to an acceptance criterion of a card of Phase 4.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues, the label `v2` and the Projects board (only after the owner's yes)
- This card, and the `**Issue:**` line of the cards 81 to 87

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before creating anything on GitHub.
