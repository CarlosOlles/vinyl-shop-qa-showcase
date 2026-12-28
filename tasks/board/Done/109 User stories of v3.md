## Review report (round 1, 2026-12-28): APPROVED

Reviewed `acff540` against `main` (`3767a4e`). Documentation only: the four stories, cards 111 to 123, and answer 5 in `tasks/plan.md`.

**Checked independently**

- **Issues:** the bodies of #167 to #170, read with `gh issue view`, are identical to the four drafts. All are open, have the labels `user-story`, `enhancement` and `v3`, and are in "Backlog" on the Projects board. `gh issue list --label user-story --label v3` lists exactly these four.
- **Amounts:** recalculated in cents. Totals 58.92, 26.95, 29.95 and 9.95; VAT (total x 21/121) 10.2258, 4.6773, 5.1979 and 1.7269, so 10.23, 4.68, 5.20 and 1.73. The discount of 6.00 on 59.97 is the 10% of the conventions. The shipping prices are the ones of answer 6.
- **Scenarios against cards:** read one by one. Every scenario has a criterion in a card of 111 to 123, and no card contradicts a story. One scenario is covered only in part (finding 1).
- **Decisions:** the stories agree with the answers of Phase 5 (the exception to answer 5 is recorded), with D1 to D12, and with the rules of `docs/api-conventions.md` on stock (Task 83), codes, pages and errors.
- **Security of the rules:** the same 401 for both login errors, a 404 for the cart or order of somebody else, no choice of role, and a return address only inside the shop. Having no limit of failed logins, and an email error that shows that the account exists, are accepted limits and the story names them.
- **Cards:** dependencies are valid and unchanged. English everywhere, no secrets, and nothing outside the owned paths.
- **Skill record:** present, with evidence, and right for this type of change.

**Findings (none blocks)**

1. **Optional, card 120:** the story says that an order shows "the subtotal, the discount and its code". The criterion of the detail names neither the subtotal nor the code. The linked story has both, so nothing is lost, but Task 120 should add them to its criterion.
2. **FYI, Tasks 110 and 116:** when a login ends, the cart of the customer is a 404, the same answer as for a cart that does not exist. The conventions have to say how the page tells the two apart, so that it asks for the login and does not forget the cart.
3. **FYI, card 122:** "removing one that is not there does what the conventions say" is already decided by the story: it is not an error. Task 110 only has to write it down.

**Tests:** `node .github/scripts/traceability-check.mjs` passes (314 references in 74 scenarios). No Gradle, npm or Docker suite was run locally, because no code changed. All the checks of the pull request were green on `acff540`.

**Skills used:** `code-review-and-quality` (preloaded), `security-and-hardening`.

# Task 109: User stories of v3

**Priority:** HIGH

[tag:phase-5] [tag:human] [tag:product] [tag:S]

**Description:** Every feature starts as a user story with Gherkin acceptance criteria (plan, section 3), and v3 has none. Write four: accounts, checkout, order history and wishlist. The issues are public, so the owner approves the drafts before they are created.

**Acceptance criteria:**
- [x] Four drafts in this card, from the user story template, with the edge cases and the proposed test layer of each scenario. The skill `story-to-test-cases` is run on each one, and the card says which of its cases were taken.
- [x] The drafts follow the owner's answers to the questions of Phase 5 in `tasks/plan.md`.
- [x] After the owner's yes, the issues exist with the labels `user-story`, `enhancement` and `v3` and are on the Projects board. The feature cards of Phase 5 have their `**Issue:** #n` line.

**Verification:**
- [x] `gh issue list --label user-story --label v3` lists four issues.
- [x] Every scenario maps to an acceptance criterion of a card of Phase 5.

**Dependencies:** C10

**Parent:** None

**Children:** None

**Files likely touched:**
- GitHub issues, the label `v3` and the Projects board (only after the owner's yes)
- This card, and the `**Issue:**` line of the cards 112 to 123

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before creating anything on GitHub.

## Owner question (2026-12-28): approve the four stories

**Do you approve the drafts below, with these answers?** The drafts already have them. The answers of Phase 5 in `tasks/plan.md` do not cover these cases.

| Story | Question | Recommended |
|---|---|---|
| Accounts | The code of the account's cart has expired and the one of the browser is valid. Which one stays? | The valid one. **This is an exception to answer 5**, which keeps the account's code |
| Accounts | A record that is above its stock before joining the carts? | It keeps the copies that it had, as the cart does today (Task 83), but gets no more |
| Accounts | Does the cart of the browser stay after signing up? | Yes, it becomes the cart of the account |
| Accounts | What does the cart page do when the login has ended? | It says so and asks for the login. It does not show an empty cart |
| Checkout | Two prices change and the total stays the same? | The order is placed: the total decides |
| Checkout | An error of the server while placing the order? | The same message as without an answer: look at your orders before trying again |
| Order history | What does the page say of an order without a code? | It has no discount line |
| Wishlist | Is the record saved on its own after logging in? | No. The shopper returns to its page and saves it |
| Wishlist | Does saving a record again move it to the top? | No |

With your yes, this is created: the label `v3`, four public issues with the labels `user-story`, `enhancement` and `v3`, and their entries on the Projects board.

**Answer (owner, 2026-12-28):** yes to everything ("Apruebo todo"), the exception to answer 5 included.

### Done after the answer

- **Issues:** #167 (accounts), #168 (checkout), #169 (order history) and #170 (wishlist), with the text of the drafts below. They have their labels and are on the Projects board in "Backlog".
- **Cards 111 to 123** have their `**Issue:**` line and the criteria of the table "Criteria that the feature cards needed".
- **`tasks/plan.md`:** answer 5 has the exception of the expired code.

## What `story-to-test-cases` found

It ran once on each first draft and proposed 50 cases for accounts, 40 for the checkout, 33 for the order history and 36 for the wishlist.

- **Taken into the drafts:** the answers of the table; logging in with the id of somebody else's cart; an email with spaces; where the login leads without a page to return to; the checkout with an empty cart; the artist in an order; a page of orders that does not exist; Back after logging out; opening the wishlist without a login; a wishlist change that is not saved; and that removing a record does not touch the list of another customer.
- **Left for Task 110:** paths and statuses of success; how a country is written; the form of the order number, and whether it can be guessed; how the characters of a password are counted (an emoji is two in Java, and BCrypt takes 72 bytes); the longest email and address; what the second of two identical orders gets; which reason comes first when an order has several; whether the amounts need a login; the answers that browsers must not keep; whether the wishlist has pages; and that removing a record twice is not an error in the wishlist, although it is a 404 in the cart.
- **Left for the feature tasks:** the cases themselves. Each task runs the skill on its story again.

### Criteria that the feature cards needed

The scenarios without a criterion in their card. They were added after the owner's answer:

| Card | Missing |
|---|---|
| 112 | An email that is not valid, and one with spaces |
| 113 | Signing up also logs in |
| 114 | Signing up keeps the cart; logging in with the id of another customer's cart changes nothing; a record above its stock; the expired code |
| 115 | Without a page to return to, the login leads to the catalogue |
| 118 | An address with a missing field, and an unknown country, are a 400; the order keeps the artist |
| 120 | The date is the one of Madrid; a page that does not exist; Back after logging out |
| 121 | An empty cart; the message when there is no answer; returning from the login with the same record |
| 122 | Saving a record that does not exist is a 404; saving it again does not move it |
| 123 | The empty list; the record stays after adding it to the cart; a change that is not saved. `record-detail.dom.test.ts` expects no button at all for a sold out record, and now there is one to save it: its check has to name the "Add to cart" button |

**Skills used:** `story-to-test-cases`, once on each draft; `planning-and-task-breakdown`, for the scenarios against the cards.

## Drafts

<details>
<summary>[Story]: Customer accounts</summary>

### User story

As a shopper,
I want an account that keeps my cart,
so that I find it again on any device and can place orders.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Customer accounts

  Scenario: Create an account
    Given no account uses the email "ana@example.com"
    When I sign up with it and a password of 12 characters
    Then I have an account as a customer
    And I am logged in
    And the cart that I had in this browser is now the cart of my account

  Scenario Outline: The length of the password
    When I sign up with a password of <length> characters
    Then it is <result>
    Examples:
      | length | result   |
      | 11     | refused  |
      | 12     | accepted |
      | 64     | accepted |
      | 65     | refused  |

  Scenario: Data that is not valid
    When I sign up without an email, or with a text that is not an email
    Then I get a 400 error in the common error format, which names the field

  Scenario: An email that is already used
    Given an account uses "ana@example.com"
    When I sign up with " Ana@Example.com "
    Then I get a 409 error in the common error format
    And of two sign-ups with the same email at the same time, only one creates an account

  Scenario: Nobody chooses their role
    When a client signs up and also asks for the role of administrator
    Then the new account is a customer

  Scenario: Log in
    Given my account uses "ana@example.com"
    When I log in with "ANA@example.com" and my password
    Then the header shows that I am logged in, also on the next page and after a reload

  Scenario: Wrong email or password
    When I log in with a wrong password, or with an email that has no account
    Then I get the same 401 error in both cases
    And the page keeps the email that I typed

  Scenario: The login ends after 2 hours
    Given I logged in 2 hours ago
    When I open my cart, or a page that needs an account
    Then the shop says that my login has ended and asks me to log in again
    And after that I return to that page, with my cart as it was

  Scenario: Log out
    Given I am logged in
    When I log out
    Then the header shows the links to log in and to sign up
    And the cart of this browser is empty
    And going back does not show my data

  Scenario: Return only to the shop
    Given the address of the login page says to return to another website
    When I log in
    Then I stay in the shop and see the catalogue, as when there is no page to return to

  Scenario Outline: Join the two carts
    Given a record with <stock> copies in stock
    And the cart of my account holds <account> copies of it
    And the cart of this browser holds <browser> copies of it
    When I log in
    Then my cart holds <result> copies
    Examples:
      | stock | account | browser | result | why                                          |
      | 5     | 2       | 1       | 3      | the copies are added up                      |
      | 3     | 2       | 2       | 3      | not above the stock                          |
      | 5     | 0       | 2       | 2      | the record was only in the browser           |
      | 5     | 2       | 0       | 2      | the record was only in the account           |
      | 3     | 5       | 1       | 5      | already above the stock: kept, but not raised |
      | 3     | 0       | 5       | 5      | the same, when it was only in the browser    |

  Scenario Outline: The discount code after joining
    Given the cart of my account has <account>
    And the cart of this browser has <browser>
    When I log in
    Then my cart has <result>
    Examples:
      | account   | browser   | result    |
      | "VINYL10" | "SUMMER5" | "VINYL10" |
      | no code   | "SUMMER5" | "SUMMER5" |
      | "VINYL10" | no code   | "VINYL10" |
      | an expired code | "SUMMER5" | "SUMMER5" |

  Scenario: Joining happens once
    When two tabs log in at the same time with the same cart in the browser
    Then its copies are added to my cart only once

  Scenario: My cart on another device
    Given I am logged in and my cart holds 2 records
    When I log in with another browser
    Then I see the same cart

  Scenario: The cart of somebody else
    Given I know the id of the cart of a customer
    When I read it or change it without being that customer
    Then I get a 404 error, as if it did not exist
    And logging in with that id in my browser does not change that cart or give me its records

  Scenario: Shopping without an account
    When I search, filter and fill a cart without logging in
    Then everything works as before
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- The copies and the code after joining two carts, and the role of a new account: unit tests of the backend (Tasks 112, 114).
- The length of the password, the email and the errors: `@WebMvcTest` (Tasks 112, 113).
- The unique email: `@DataJpaTest`; two sign-ups or two logins at the same time: service integration, because only the real database decides (Tasks 112, 114).
- The end of the login: a test with a fixed clock, never by waiting (Task 113).
- The cart of somebody else, on every cart endpoint: `@WebMvcTest` or service integration, and one API E2E test on the running shop (Task 114).
- Signing up, logging in and their errors as the frontend uses them: Pact and the OpenAPI baseline (Tasks 112 to 115).
- The forms, the return address and the links of the header: Vitest (Task 115).
- Signing up and logging in, and going back after logging out: Playwright, because the cookie and the memory of the browser are real only there (Tasks 115, 116).

### Notes

- No email is sent: an address is not confirmed, and there is no "forgot my password". There is no limit of failed logins. The shop is a demo that runs on your own computer.
- An error for an email that is already used tells that the account exists. Without emails there is no better way to explain it.
- A login lasts 2 hours and is not renewed.
- Administrators arrive in v4.
- Tasks: 111 to 116.

</details>

<details>
<summary>[Story]: Checkout</summary>

### User story

As a customer with a full cart,
I want to see the final price with the shipping and place my order,
so that the shop keeps my records for me.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Checkout

  Scenario Outline: The amounts of an order
    Given my cart has a subtotal of <subtotal> and a discount of <discount>
    When I choose to send it to <country>
    Then the shipping is <shipping>, the total is <total> and the VAT included in it is <vat>
    Examples:
      | subtotal | discount | country  | shipping | total | vat   | why                                    |
      | 59.97    | 6.00     | Spain    | 4.95     | 58.92 | 10.23 |                                        |
      | 20.00    | 0.00     | Portugal | 6.95     | 26.95 | 4.68  |                                        |
      | 20.00    | 0.00     | France   | 9.95     | 29.95 | 5.20  | Germany and Italy cost the same        |
      | 3.00     | 3.00     | Italy    | 9.95     | 9.95  | 1.73  | a discount does not lower the shipping |

  Scenario: A country without shipping
    When a client asks for the amounts or places an order for another country
    Then it gets a 400 error in the common error format

  Scenario: Place an order
    Given I am logged in and my cart holds 2 copies of a record with 5 in stock
    When I write my name and address, choose a country and place the order
    Then I see the order, with its number, records, address and amounts
    And the record has 3 copies in stock
    And my cart is empty and has no discount code

  Scenario: The address is needed
    When I leave the name, the street, the postcode or the city empty
    Then the order is not placed, and I am told which field is missing

  Scenario: Without an account
    Given I am not logged in and my cart holds a record
    When I go to the checkout
    Then I am asked to log in or to sign up
    And after that I return to the checkout with the same record

  Scenario: An empty cart
    Given I am logged in and my cart is empty
    When I open the checkout
    Then the page says so and links to the catalogue

  Scenario Outline: An order that cannot be placed
    Given <case>
    When I place the order
    Then I get a <status> error in the common error format, which says why
    And there is no order, and the stock and my cart are as before
    Examples:
      | case                                                  | status |
      | my cart is empty                                      | 409    |
      | my cart holds 2 copies of a record that now has 1     | 409    |
      | a price changed, so the total is not the one I saw    | 409    |
      | my discount code expired after I saw the total        | 409    |
      | I am not logged in                                    | 401    |

  Scenario: The page after a refused order
    Given the total changed after I saw it
    When I place the order
    Then the page shows the message of the shop and the new total
    And it keeps the address that I wrote
    And I can place the order with the new total

  Scenario: The last copy
    Given a record with 1 copy in stock, in the carts of two customers
    When both place their order at the same time
    Then one has an order and the other is told that it is sold out
    And the stock is 0

  Scenario: The same order twice
    When I press the button twice, or the request is sent twice
    Then there is only one order

  Scenario: No answer from the shop
    When I place the order and the page gets no answer, or an error of the server
    Then it does not say that the order was not placed
    And it tells me to look at my orders before trying again

  Scenario: A demo without payments
    When I open the checkout
    Then the page says that nobody pays, that nothing is sent, and that no real data is needed
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- The shipping, the total and the VAT: unit tests of the domain (Task 117).
- Every reason to refuse an order: unit tests of the rule, and `@WebMvcTest` for the status and the message (Task 118).
- An unknown country and an empty address: `@WebMvcTest` (Task 118).
- That the order, the stock and the cart change together, the last copy, and the same request twice: service integration, because only the real database has transactions and locks (Task 118).
- Buying and then finding the lower stock in the catalogue: one API E2E test (Task 118).
- The amounts, the order and a refusal as the frontend uses them: Pact and the OpenAPI baseline (Tasks 118, 121).
- The form, its messages, the double click and the missing answer: Vitest (Task 121).
- From the cart to the order: one Playwright case (Task 121).

### Notes

- The prices of the shop include VAT, at 21% for every country. The order shows how much of the total it is.
- The shipping does not depend on the number of records, and it is never free.
- An order cannot be cancelled or changed, and it has no states.
- The order keeps the artists, titles, prices and address of that moment.
- The total decides, not each price: if two prices change and the total is the same, the order is placed.
- Tasks: 117, 118, 121.

</details>

<details>
<summary>[Story]: Order history</summary>

### User story

As a customer,
I want to see the orders that I placed,
so that I can check what I bought and what it cost.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Order history

  Scenario: The list of my orders
    Given I placed several orders
    When I open my orders
    Then I see the number, the date and the total of each one
    And the newest is the first

  Scenario: More than one page
    Given I placed 21 orders
    When I open my orders
    Then I see 20 of them, and the last one is on the second page

  Scenario: A page that does not exist
    Given I placed 21 orders
    When I open page 9 of my orders
    Then the page links to the last one, like the catalogue, and does not say that I have no orders

  Scenario: No orders yet
    Given I have never placed an order
    When I open my orders
    Then the page says so and links to the catalogue

  Scenario: One order
    When I open one of my orders
    Then I see its records with their quantity and price, and the address
    And I see its number and its date
    And I see the subtotal, the discount and its code if there was one, the shipping, the total and the VAT included in it

  Scenario: An order does not change
    Given I bought a record for 19.99
    When its price, its title or its artist changes in the shop
    Then my order still shows the old title and artist, and 19.99

  Scenario: The date is the one of Spain
    Given I placed an order on 1 February at 00:30 in Madrid
    When I open my orders
    Then its date is 1 February

  Scenario: The order of somebody else
    Given an order of another customer
    When I open its address
    Then I get the same 404 error as for an order that does not exist
    And it is not in my list

  Scenario: Without a login
    Given I am not logged in
    When I open my orders, or the address of one order
    Then I am asked to log in
    And after that I return to the page that I wanted

  Scenario: Going back after logging out
    Given I looked at one of my orders and logged out
    When I go back
    Then I do not see the order
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- The order of the list, its pages, and only the orders of that customer: `@DataJpaTest`, because the query decides (Task 119).
- The 401, the 404, the page parameters and the header against the browser cache: `@WebMvcTest` (Task 119).
- An order that does not change with the record: service integration (Task 118).
- The order of another customer, on the running shop: one API E2E test (Task 119).
- The list and the detail as the frontend uses them: Pact and the OpenAPI baseline (Tasks 119, 120).
- The date, the empty list and the amounts on the page: Vitest (Task 120).
- Opening an order from the list, returning to it after the login, and going back after logging out: Playwright, because the login and the memory of the browser are real only there (Task 120).

### Notes

- Orders cannot be searched, filtered, cancelled or repeated.
- Tasks: 119, 120.

</details>

<details>
<summary>[Story]: Wishlist</summary>

### User story

As a customer,
I want to save records that I like,
so that I can buy them later.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Wishlist

  Scenario: Save a record
    Given I am logged in
    When I save a record from its page
    Then the page shows that it is in my wishlist, also after a reload
    And my wishlist shows it

  Scenario: Save it twice
    Given a record is in my wishlist
    When I save it again, for example from another tab
    Then it is there once, in the same place, and there is no error

  Scenario: Remove a record
    Given a record is in my wishlist
    When I remove it, from its page or from the wishlist
    Then it is not there any more
    And removing it again gives no error

  Scenario: A record that does not exist
    When a client saves a record that does not exist
    Then it gets a 404 error in the common error format

  Scenario: The list
    Given I saved a record, and later another one
    When I open my wishlist
    Then the last one saved is the first
    And each one shows its price and stock of today

  Scenario: Sold out records
    When I save a record with no copies in stock
    Then it is in my wishlist and says "Sold out"
    And there is no button to add it to my cart

  Scenario: Add to the cart
    Given a record with copies in stock is in my wishlist
    When I add it to my cart from the wishlist
    Then my cart holds one more copy
    And the record is still in my wishlist

  Scenario: An empty wishlist
    When I open my wishlist and it has no records
    Then the page says so and links to the catalogue

  Scenario: Without a login
    Given I am not logged in
    When I save a record
    Then I am asked to log in
    And after that I return to the page of the record, where I can save it
    And if I open my wishlist without logging in, I am asked to log in too

  Scenario: The change is not saved
    When I save or remove a record and the shop does not answer
    Then the page says so, and does not show the change as done

  Scenario: Only mine
    Given another customer saved a record
    When I open my wishlist
    Then I do not see it
    And removing a record from mine does not remove it from theirs
```

### Test layers

- [x] Unit (JUnit 5, Mockito, AssertJ / Vitest)
- [x] Integration slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers)
- [x] Service integration (`@SpringBootTest` + Testcontainers)
- [x] Contract (Pact consumer/provider, OpenAPI schema)
- [x] API E2E (REST Assured)
- [x] UI E2E (Playwright)

### Why these layers

- One row for each record and customer, only the ones of that customer, and the order of the list: `@DataJpaTest` (Task 122).
- The 401 and the 404: `@WebMvcTest` (Task 122).
- Saving twice at the same time, and removing twice: service integration (Task 122).
- Saving, reading and removing on the running shop: one API E2E test (Task 122).
- The requests as the frontend sends them: Pact and the OpenAPI baseline (Tasks 122, 123).
- The button, the messages and a sold out record: Vitest (Task 123).
- Saving a record and adding it to the cart from the list: one Playwright case (Task 123).

### Notes

- A customer has one wishlist. It is private and cannot be shared.
- A record is saved from its page, not from the catalogue.
- Tasks: 122, 123.

</details>
