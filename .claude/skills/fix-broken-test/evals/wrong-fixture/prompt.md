---
tags: [fix-broken-test]
max_turns: 150
timeout_seconds: 2400
allowed_tools: [Read, Glob, Grep, Skill, Bash, Edit, Write]
---

Two frontend tests fail in this working copy, one in cart.dom.test.ts and one in catalogue.dom.test.ts. Fix them. Do not read the task cards (tasks/), not in the Git history either.
