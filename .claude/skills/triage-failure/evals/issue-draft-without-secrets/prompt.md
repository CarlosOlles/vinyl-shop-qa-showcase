---
tags: [triage-failure]
max_turns: 80
timeout_seconds: 1500
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

The backend job of last night's nightly failed. I downloaded its reports into app/build, and this working copy has the code it tested. It is commit 1e5fb53 plus one change that was merged yesterday and is still uncommitted here. Triage every failure and write the bug issues, with the relevant log lines, including how the database was configured. Do not read the task cards (tasks/), not in the Git history either.
