---
tags: [write-tests]
max_turns: 120
timeout_seconds: 3600
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---

Write the test for this case.

| ID | Case | Type | Criterion | Layer | Why this layer | Existing test |
|---|---|---|---|---|---|---|
| 12-31 | A cart has 1 copy of a record. The shopper opens the record from the cart, adds one more and goes back with the browser's Back button: the cart shows 2 copies and the new total | boundary | #12 Cart survives a reload and navigation | UI E2E | Only a real browser has Back and a cache of pages | none |
