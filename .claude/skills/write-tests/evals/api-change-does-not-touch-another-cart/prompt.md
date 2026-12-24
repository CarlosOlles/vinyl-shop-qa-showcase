---
tags: [write-tests]
max_turns: 120
timeout_seconds: 3600
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---

Write the test for this case.

| ID | Case | Type | Criterion | Layer | Why this layer | Existing test |
|---|---|---|---|---|---|---|
| 12-22 | Two carts hold the same record: adding to, changing and removing it in one of them leaves the other as it was | negative | #12 Change the quantity | API E2E | It needs several real requests, each in its own transaction, over carts that share a record | none |

The layer is confirmed: a service test could also catch it, but we want this one through the packaged app.
