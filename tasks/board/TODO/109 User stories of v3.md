# Task 109: User stories of v3

**Priority:** HIGH

[tag:phase-5] [tag:human] [tag:product] [tag:S]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), and v3 has none. Write four: accounts, checkout, order history and wishlist. The issues are public, so the owner approves the drafts before they are created.

**Acceptance criteria:**
- [ ] Four drafts in this card, from the user story template, with the edge cases and the proposed test layer of each scenario. The skill `story-to-test-cases` is run on each one, and the card says which of its cases were taken.
- [ ] The drafts follow the owner's answers to the questions of Phase 5 in `tasks/plan.md`.
- [ ] After the owner's yes, the issues exist with the labels `user-story`, `enhancement` and `v3` and are on the Projects board. The feature cards of Phase 5 have their `**Issue:** #n` line.

**Verification:**
- [ ] `gh issue list --label user-story --label v3` lists four issues.
- [ ] Every scenario maps to an acceptance criterion of a card of Phase 5.

**Dependencies:** C10

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues, the label `v3` and the Projects board (only after the owner's yes)
- This card, and the `**Issue:**` line of the cards 112 to 123

**Estimated scope:** S

**Notes:**
- Do not start before the owner has answered the questions of Phase 5.
- Stops with `NEEDS-OWNER` before creating anything on GitHub.
