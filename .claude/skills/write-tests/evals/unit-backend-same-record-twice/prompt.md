---
tags: [write-tests]
max_turns: 120
timeout_seconds: 3600
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---

Write the test for this case.

| ID | Case | Type | Criterion | Layer | Why this layer | Existing test |
|---|---|---|---|---|---|---|
| 12-07 | Adding 3 copies of a record to a cart that already has 2 of it leaves one line with 5 copies | positive | #12 Adding a record already in the cart increments its quantity | Unit (backend) | It is list handling inside the cart, without a database or HTTP | none |
