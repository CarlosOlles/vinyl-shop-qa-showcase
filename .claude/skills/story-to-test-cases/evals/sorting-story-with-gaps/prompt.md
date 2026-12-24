---
tags: [story-to-test-cases]
max_turns: 60
timeout_seconds: 1200
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

Propose the test cases for this story: which cases, at which layer each one goes and why, and which ones a test already covers.

[Story]: Sort the catalogue

As a record collector,
I want to sort the catalogue by price, year or newest,
so that I find the records I want sooner.

Scenario: Sort by price
  When I sort the catalogue by price
  Then the cheapest record is first

Scenario: Sorting works together with filters and pagination
  Given I filtered the catalogue by style "Jazz"
  When I sort by year and walk every page
  Then every matching record appears exactly once, in order
