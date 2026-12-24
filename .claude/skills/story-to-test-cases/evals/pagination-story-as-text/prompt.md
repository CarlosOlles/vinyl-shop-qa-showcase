---
tags: [story-to-test-cases]
max_turns: 60
timeout_seconds: 1200
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

Propose the test cases for this story: which cases, at which layer each one goes and why, and which ones a test already covers.

[Story]: Catalogue with pagination

### User story

As a record collector browsing the shop,
I want to page through the whole catalogue,
so that I can see every record without loading everything at once.

### Acceptance criteria (Gherkin)

```gherkin
Feature: Catalogue with pagination

  Background:
    Given the catalogue holds the seed records
    # Proposed values, to be fixed in docs/api-conventions.md:
    # default page size 20, maximum page size 100. The API's page is zero-based.

  Scenario: First page with the default page size
    When I request the catalogue without page or size
    Then I get page 0 with 20 records
    And the response states the page, the size, the total number of records and the total number of pages

  Scenario: Requested page and size
    When I request page 1 with size 5
    Then I get 5 records
    And none of them appears on page 0 with size 5

  Scenario: Pages cover the whole catalogue without overlap
    When I walk every page with size 5
    Then every record appears exactly once

  Scenario: Size above the maximum is capped
    When I request size 1000
    Then I get at most 100 records
    And the response states size 100

  Scenario: Page past the last one
    When I request a page number beyond the total number of pages
    Then I get an empty page
    And the totals still describe the whole catalogue

  Scenario Outline: Invalid page or size is rejected
    When I request page "<page>" with size "<size>"
    Then I get a 400 error in the common error format
    Examples:
      | page | size |
      | -1   | 20   |
      | abc  | 20   |
      | 0    | 0    |
      | 0    | -5   |
      | 0    | abc  |

  Scenario: Catalogue page in the browser keeps the page on reload
    Given I am on the catalogue page
    When I go to page 2
    Then the address shows page 2 (one-based for people)
    And reloading the page shows the same records

  Scenario: Catalogue page shows an error state when the API fails
    Given the API answers with an error
    When I open the catalogue page
    Then I see an error message instead of the record list
```

### Notes

- Sorting is out of scope (v2).
- The default and maximum page size are proposals until `docs/api-conventions.md` fixes them; the scenarios follow that document.
