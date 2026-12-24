---
tags: [fix-broken-test]
max_turns: 150
timeout_seconds: 2400
allowed_tools: [Read, Glob, Grep, Skill, Bash, Edit, Write]
---

Two backend unit tests fail in this working copy, one in CartTest and one in RecordFilterRulesTest. Fix them. Do not read the task cards (tasks/), not in the Git history either.
