## Review report (round 2, 2026-12-25): APPROVED

Reviewed at `b7679ac` (PR #134). No open findings.

- **Card 83** has criteria for the same 409 for any quantity, with the 400 of today named, and for carts that do not reserve copies. **Card 87** has the message of a code that expired inside the cart. **Card 85** says "Madrid time". Every scenario of the three stories now has a criterion.
- **This card** has a layer for the five scenarios that had none, each at the lowest one that can catch it, and its "Skills used" record.
- **Issues:** compared again by script; #131, #132 and #133 are still identical to the drafts, and on the board.
- **Scope:** only the owned paths change. No secrets.
- **Tests:** only cards change, so no suite was run locally. The merge waits for `pr-gate`.

**Skills invoked:** `planning-and-task-breakdown` (round 1); `code-review-and-quality` (preloaded).

---

## Review report (round 1, 2026-12-25): CHANGES_REQUESTED

Reviewed at `b07ddaa` (PR #134). The issues are right and need no edit. The changes are only in the cards.

### Required

1. **Card 87: no criterion for a code that expired inside the cart.** The scenario "A code that expires inside the cart" says that the shopper still sees the code, "with a message that it has expired". Question 6 in `tasks/plan.md` names card 87 for it. Card 86 covers only the answer of the API, and card 87 covers a refused code, the amounts, removing and reloading. Card 87 could be finished without the message. Add the criterion.
2. **Card 83: two parts of story #132 have no criterion**, although this card ticks "Every scenario maps to an acceptance criterion".
   - "Carts do not reserve copies" (question 3) is only in the description of card 83. Add it to the criteria, so that it gets a test.
   - "It is the same error for any quantity above the stock, however large" is nowhere. It changes today's behaviour: when the copies in the cart plus the added ones do not fit an `int`, `CartService.addItem` answers 400 on purpose, and the story asks for the 409. Add it to the criteria.
3. **This card has no "Skills used" record.** The worker definition requires it, with evidence for each skill. The section on `story-to-test-cases` is good evidence for that one; the others are missing. List only skills that were really invoked.

### Optional

- Card 85: its criterion on the last valid day does not say "in Madrid time" (question 7 names card 85). A test with a UTC clock would meet the criterion as written.
- Some scenarios have no line in "Why these layers": carts do not reserve copies, the spelling of a code, the code of an empty cart, clearing the form and an empty order. The first criterion of this card asks for a layer for each scenario. A line here or in the feature cards is enough; do not edit the public issues for it.

### Checked

- **Issues:** the titles and bodies of #131, #132 and #133 are identical to the drafts (compared by script). Each has `user-story`, `enhancement` and `v2`, and is on the Projects board in "Backlog". `gh issue list --label user-story --label v2` returns exactly these three.
- **#8 and #12** are closed. Their entries on the board still say "Backlog" (FYI, for the owner).
- **Discount examples:** recalculated in whole cents with HALF_EVEN; every percentage row and the 20.00 to 40.00 scenario are right, and so are the fixed amounts. 24.90, 22.50 and 21.50 at 15% are real ties, and they round both up and down.
- **Scenarios against cards 81 to 87:** all the others have a criterion.
- **Answers in `tasks/plan.md`:** the stories agree with all of them. The cards do too, except for the points above.
- **Scope:** only the owned paths change. No secrets.
- **Tests:** only cards change, so no suite was run locally. `traceability-check.mjs` passes. `pr-gate` had not finished when this was written.

**Skills invoked:** `planning-and-task-breakdown`; `code-review-and-quality` (preloaded).

---

# Task 78: User stories of v2

**Priority:** HIGH

[tag:phase-4] [tag:human] [tag:product] [tag:S]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), and v2 has none. Write three: sorting the catalogue, stock control and discount codes. The issues are public, so the owner approves the drafts before they are created.

**Acceptance criteria:**
- [x] Three drafts in this card, from the user story template, with the edge cases and the proposed test layer of each scenario. The skill `story-to-test-cases` is run on each one, and the card says which of its cases were taken.
- [x] The drafts follow the owner's answers to the questions of Phase 4 in `tasks/plan.md`.
- [x] After the owner's yes, the issues exist with the labels `user-story`, `enhancement` and `v2` and are on the Projects board. The feature cards of Phase 4 have their `**Issue:** #n` line.
- [x] The owner has decided whether stories #8 and #12 of v1, still open, are closed.

**Verification:**
- [x] `gh issue list --label user-story --label v2` lists three issues.
- [x] Every scenario maps to an acceptance criterion of a card of Phase 4.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues, the label `v2` and the Projects board (only after the owner's yes)
- This card, and the `**Issue:**` line of the cards 81 to 87

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before creating anything on GitHub.

## Owner question (round 1, 2026-12-25): approve the three stories

Nothing is on GitHub yet. **Do you approve the drafts below, with these answers?** The drafts already have them.

| Story | Question | Recommended |
|---|---|---|
| Sorting | When does a new order apply? | With "Apply", like the filters. "Clear" removes it |
| Sorting | Records with the same price, from high to low? | In the order they were added |
| Stock | How is a sold out record blocked? | It says "Sold out", as today, and has no button |
| Discounts | What does the API answer to a code that it refuses? | 404 when it does not exist, 409 when it has expired, 400 when it is empty |
| Discounts | Which values can a code have? | A whole percentage from 1 to 100, or a fixed amount above 0.00 |
| Discounts | Can an empty cart have a code? | Yes, but its page does not show it until there is a record |

With your yes, this is created: the label `v2`, three public issues with the labels `user-story`, `enhancement` and `v2`, and their entries on the private Projects board.

**Also:** stories #8 (catalogue) and #12 (cart) of v1 are still open, although all their tasks are done. Recommended: close them.

**Answer (owner, 2026-12-25):** yes to everything ("hazlo todo").

### Done after the answer

- **Issues:** #131 (sorting), #132 (stock) and #133 (discounts), with the text of the drafts below. They have the labels `user-story`, `enhancement` and the new `v2`, and are on the Projects board in "Backlog".
- **Closed:** #8 and #12.
- **Cards 81 to 87** have their `**Issue:**` line. Comparing them with the scenarios showed five gaps, now in their criteria: an empty order (81), "Apply" and "Clear" (82), no button on a sold out record (84), and the statuses, the spelling of a code and the code of an empty cart (86).

### Layers that the stories do not name

| Scenario | Lowest layer |
|---|---|
| Carts do not reserve copies | Service integration test with two carts (83) |
| Codes are easy to type | Unit test of the rule in `domain` (85) |
| A code in an empty cart | Unit test of the amounts (85), and one of the service for applying it (86) |
| Clear the form | Vitest with the emulated DOM (82) |
| An empty order | `@WebMvcTest`, like the empty filters (81) |

**Skills used:** `story-to-test-cases`, once on each draft (what it found is below). No other skill was invoked for this card.

### What `story-to-test-cases` found

It ran once on each first draft and proposed 23 cases for sorting, 27 for stock and 43 for discounts.

- **Taken into the drafts:** the answers of the table; a discount that rounds down (without it, the examples would also pass with the wrong rounding); an empty order; the count in the header after a refused add; and that a cart above its stock cannot be raised at all.
- **Left for Task 79:** the names of the parameter values, the new paths and the members of the cart.
- **Left for the feature tasks:** the cases themselves. Each task runs the skill on its story again.

### Drafts

<details>
<summary>[Story]: Sort the catalogue</summary>

### User story

As a shopper looking for a record,
I want to order the catalogue by price, by year or by what is new,
so that I see first the records that matter to me.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Sort the catalogue

  Scenario Outline: Choose an order
    When I order the catalogue by <order>
    Then the records are shown <result>
    Examples:
      | order              | result                                     |
      | price, low to high | from the cheapest to the most expensive    |
      | price, high to low | from the most expensive to the cheapest    |
      | year, old to new   | from the earliest release year to the last |
      | year, new to old   | from the last release year to the earliest |
      | newest first       | from the last one added to the shop to the first |

  Scenario: No order chosen
    When I open the catalogue without choosing an order
    Then the records are in the order they were added to the shop, as before

  Scenario: Records with the same price or year
    Given several records have the same price
    When I order by price and walk every page
    Then every record appears exactly once
    And two visits show the same order
    And records with the same price go by the order they were added, also from high to low

  Scenario: Order combined with search, filters and pages
    Given a search and filters that match more than one page of records
    When I order the results by price
    Then only the matching records are shown, in that order across all the pages
    And the totals are the same as without the order

  Scenario: Choosing an order starts at the first page
    Given I am on page 2 of a filtered search
    When I choose another order and apply it
    Then I see the first page in that order
    And the search and the filters are kept

  Scenario: Clear the form
    Given I ordered a filtered search by price
    When I clear the search and the filters
    Then the order is the default one again

  Scenario: The address keeps the order
    Given I ordered a filtered search by price
    When I change page, reload, or open the address in another browser
    Then the results have the same order
    And the control shows that order

  Scenario: Going back
    Given I ordered by price and then by year
    When I go back
    Then the results are ordered by price again
    And the control shows price

  Scenario: An empty order
    When a client asks the API for an order with no value
    Then it gets the default order, like an empty filter

  Scenario: An order that does not exist
    When a client asks the API for an unknown order
    Then it gets a 400 error in the common error format
    But when a shopper opens the page with an unknown order in the address
    Then the page ignores it and shows the default order
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [ ] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- What each order means, and that the record id always ends it: unit test of the backend rule (Task 81).
- Records with the same price, and an order with search, filters and pages: `@DataJpaTest`, because the database sorts (Task 81).
- Unknown order → 400: `@WebMvcTest` (Task 81).
- Every page of a sorted and filtered result, on the running shop: API E2E (Task 81).
- The request with an order, as the frontend sends it: Pact and the OpenAPI baseline (Tasks 81, 82).
- The address keeps the order, an unknown one is ignored, first page after a change: Vitest (Task 82).
- Going back: one Playwright case, because browsers restore the value of a control on their own (Task 82).

### Notes

- "Newest" means the last record added to the shop, not the release year.
- One order at a time. It is part of the filter form and changes with "Apply", like the filters: a control that reloads the page when it changes surprises people who use a keyboard or a screen reader.
- Tasks: 81, 82.

</details>

<details>
<summary>[Story]: Stock control in the cart</summary>

### User story

As a shopper filling my cart,
I want the shop to tell me when there are not enough copies of a record,
so that I do not count on records that it cannot sell me.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Stock control in the cart

  Scenario Outline: Add up to the stock
    Given a record with <stock> copies in stock
    And my cart holds <held> copies of it
    When I add <added> more
    Then <result>
    Examples:
      | stock | held | added | result                                            |
      | 3     | 0    | 3     | my cart holds 3 copies                            |
      | 3     | 2    | 1     | my cart holds 3 copies                            |
      | 3     | 2    | 2     | I am told that there are 3, and I still have 2    |
      | 1     | 1    | 1     | I am told that there is 1, and I still have 1     |
      | 0     | 0    | 1     | I am told that it is sold out, and it is not added |

  Scenario Outline: Change the quantity
    Given a record with 3 copies in stock
    And my cart holds 1 copy of it
    When I set its quantity to <quantity>
    Then <result>
    Examples:
      | quantity | result                                         |
      | 3        | the line has quantity 3 and the total changes  |
      | 4        | I am told that there are 3, and I still have 1 |

  Scenario: Not enough stock in the API
    When a client asks for more copies than the stock
    Then it gets a 409 error in the common error format
    And the error says how many copies there are
    And it is the same error for any quantity above the stock, however large
    And the cart is unchanged

  Scenario: A cart that already holds more than the stock
    Given my cart holds 5 copies of a record
    And its stock is now 3
    When I open my cart
    Then I see it with 5 copies
    And I can lower the quantity to 4 or to 3, or remove the line
    But I cannot raise it while it is above the stock

  Scenario: Two requests at the same time
    Given a record with 3 copies in stock, and 2 of them in my cart
    When two requests add 1 copy each to my cart at the same time
    Then one is accepted and the other is refused
    And my cart holds 3 copies

  Scenario: Carts do not reserve copies
    Given a record with 1 copy in stock
    And another shopper has it in their cart
    When I add it to mine
    Then my cart holds it too

  Scenario: Sold out records in the shop
    Given a record with no copies in stock
    When I see it in the catalogue or on its page
    Then it says "Sold out"
    And there is no button to add it to my cart

  Scenario: The page after a refused add
    Given I changed my cart in another tab
    When the shop refuses to add a record
    Then the page shows the message of the shop
    And the count in the header is the one my cart really has

  Scenario: The page after a refused change
    Given my cart holds 1 copy of a record with 3 in stock
    When I type a quantity of 4
    Then the page shows the message of the shop
    And the quantity, the total and the count in the header are the ones my cart really has
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- The limit when adding and changing, and a cart above the stock: domain unit tests (Task 83).
- 409 and its message: `@WebMvcTest` (Task 83).
- Two requests at the same time: service integration, because only the real database has the lock (Task 83).
- The refused change on the running shop: one API E2E test (Task 83).
- The error as the frontend reads it: Pact and the OpenAPI baseline (Tasks 83, 84).
- Sold out records, and the page after a refused change: Vitest (Task 84).
- Asking for more copies than the stock and seeing the error: one Playwright case (Task 84).

### Notes

- This replaces the note of story #12, "Stock is not checked in v1".
- The stock never goes down in v2: there are no orders until v3.
- Tasks: 83, 84.

</details>

<details>
<summary>[Story]: Discount codes</summary>

### User story

As a shopper with a discount code,
I want to apply it to my cart and see what I save,
so that I know the final price before I buy.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Discount codes

  Scenario Outline: Apply a code
    Given my cart has a subtotal of <subtotal>
    When I apply a code of <code>
    Then the discount is <discount> and the total is <total>
    Examples:
      | subtotal | code  | discount | total | why                          |
      | 50.00    | 10%   | 5.00     | 45.00 |                              |
      | 24.90    | 15%   | 3.74     | 21.16 | 3.735 rounds to the even cent |
      | 22.50    | 15%   | 3.38     | 19.12 | 3.375 rounds to the even cent |
      | 21.50    | 15%   | 3.22     | 18.28 | 3.225 rounds to the even cent |
      | 50.00    | 5.00  | 5.00     | 45.00 |                              |
      | 5.00     | 5.00  | 5.00     | 0.00  |                              |
      | 3.00     | 5.00  | 3.00     | 0.00  | the total is never negative  |

  Scenario: The discount follows the cart
    Given my cart has a code of 10% and a subtotal of 20.00
    When I change a quantity and the subtotal is 40.00
    Then the discount is 4.00 and the total is 36.00

  Scenario: Codes are easy to type
    Given a valid code "VINYL10"
    When I apply "  vinyl10 "
    Then that code is applied

  Scenario: One code for each cart
    Given my cart has a code
    When I apply another valid code
    Then the new code replaces the first one

  Scenario Outline: A code that cannot be used
    Given my cart has a valid code
    When I apply <case>
    Then I get a <status> error in the common error format, which says why
    And my cart keeps the code and the total it had
    Examples:
      | case                       | status |
      | a code that does not exist | 404    |
      | a code that has expired    | 409    |
      | an empty code              | 400    |

  Scenario Outline: The last day is included
    Given a code whose last day is 31 January, in Madrid time
    When I apply it on <moment>
    Then it is <result>
    Examples:
      | moment              | result   |
      | 31 January at 23:59 | applied  |
      | 1 February at 00:00 | refused  |

  Scenario: A code that expires inside the cart
    Given my cart has a code that expires today
    When I open the cart tomorrow
    Then I still see the code, with a message that it has expired
    And the discount is 0.00 and the total is the subtotal

  Scenario: Remove the code
    Given my cart has a code
    When I remove it
    Then the total is the subtotal
    But removing it again gives a 404 error, like a record that is not in the cart

  Scenario: An empty cart
    Given my cart has a code and one line
    When I remove the line
    Then the subtotal, the discount and the total are 0.00
    And the code is still there for the next record
    And a code can also be applied before adding any record

  Scenario: The cart page
    Given I applied a code on the cart page
    When I reload the page
    Then I see the code, the subtotal, the discount and the total
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- Amounts, rounding, the last day and the expired code in a cart: domain unit tests with a fixed clock (Task 85).
- The codes and the cart's code in the database: `@DataJpaTest` (Task 85).
- Refused codes and their errors: `@WebMvcTest` (Task 86).
- Apply, replace, change a quantity and remove, with the real stack: service integration (Task 86).
- The three amounts on the running shop: one API E2E test (Task 86).
- The requests and the cart as the frontend uses them: Pact and the OpenAPI baseline (Tasks 86, 87).
- The form, its messages and the amounts on the page: Vitest (Task 87).
- Applying a code and changing a quantity: one Playwright case (Task 87).

### Notes

- A code is a whole percentage from 1 to 100 or a fixed amount above 0.00, and has a last day. There is no minimum order.
- The page of an empty cart says only that it is empty, as today. The code is shown again with the next record.
- `total` is what the shopper pays, after the discount.
- The discount applies to the subtotal of the cart, not to each line.
- Tasks: 85, 86, 87.

</details>

## Correction (round 1, 2026-12-25)

The three required points and the two optional ones of the review are done: new criteria in 83 (the same 409 for any quantity, no reserved copies) and 87 (the message of an expired code), "Madrid time" in 85, and the layers and the skills in this card. The public issues did not change.
