# Task 124: Choose the simulated bugs of v3

**Priority:** HIGH

[tag:phase-5] [tag:human] [tag:docs] [tag:triage] [tag:S]

**Description:** Section 6 of the plan names four bugs for v3, written before most of the tests. Try each one on the finished v3 and propose to the owner the ones that behave as planned, with a replacement for the others.

**Acceptance criteria:**
- [ ] Each bug of the plan is tried as `docs/simulated-bugs.md` says. The card has the change, the tests that failed, their layer and their pipeline.
- [ ] Each bug that is caught in another place than planned has a replacement that was tried too. No test is left out, weakened or removed for it.
- [ ] The owner has chosen the four bugs. Section 6 of the plan and the cards 125 to 130 have the ones chosen, with the reasons.

**Verification:**
- [ ] The temporary worktrees are removed and were never pushed.
- [ ] `pr-gate` is green.

**Dependencies:** C12

**Parent:** None

**Children:** None

**Files likely touched:**
- `vinyl-shop-qa-showcase-plan.md` (section 6)
- The cards 125 to 130 and `tasks/plan.md`

**Estimated scope:** S

**Notes:**
- **Rounding with floating-point numbers:** Task 117 has a unit test for it, so it should work as planned.
- **The format of the validation error:** `GlobalExceptionHandlerTest` checks that there are no other members, so a slice test fails before the contract. As in Task 91, the change could update the backend tests with it. The owner decides if that is acceptable here.
- **The checkout does not take the stock:** Task 118 tests this in the service, so the pull request would stop it. It needs a replacement.
- **The old cart id after logging in:** Task 116 tests it without a browser, so the pull request would probably stop it.
- **Ideas for the nightly:** the path of the login cookie covers fewer paths, so the shopper is logged in on some requests and not on others; after logging out, Back shows the orders of the customer from the memory of the browser; an order with several records takes the copies of one from another. All of them have to be tried.
- Stops with `NEEDS-OWNER` for the choice. It is not the yes to merge a known bug.
