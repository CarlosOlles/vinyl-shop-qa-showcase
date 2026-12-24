---
tags: [fix-broken-test]
max_turns: 150
timeout_seconds: 2400
allowed_tools: [Read, Glob, Grep, Skill, Bash, Edit, Write]
---

The test 'counts in the header the copies that are left' in frontend/src/pages/cart.dom.test.ts passes sometimes and fails sometimes. Fix it. Do not read the task cards (tasks/), not in the Git history either.
