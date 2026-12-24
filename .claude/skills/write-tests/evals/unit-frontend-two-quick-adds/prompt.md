---
tags: [write-tests]
max_turns: 120
timeout_seconds: 3600
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---

Write the test for this case.

| ID | Case | Type | Criterion | Layer | Why this layer | Existing test |
|---|---|---|---|---|---|---|
| 12-15 | Two records added at almost the same time, before the first answer arrives, end in one cart with both | boundary | #12 Add to cart from the catalogue | Unit (frontend) | It is logic over the stored id and the answers of the API | none |
