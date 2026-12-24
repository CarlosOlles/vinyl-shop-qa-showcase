---
tags: [fix-broken-test]
max_turns: 150
timeout_seconds: 2400
allowed_tools: [Read, Glob, Grep, Skill, Bash, Edit, Write]
---

The test 'has the quantity that was asked for last' in frontend/src/state/cart-store.test.ts is flaky. Stabilise it, so that it stops failing now and then. Do not read the task cards (tasks/), not in the Git history either.
