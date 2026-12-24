---
tags: [triage-failure]
max_turns: 80
timeout_seconds: 1500
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

I ran the backend tests on this working copy and some of them failed. The reports are in app/build. Why did they fail? For each failure tell me what kind of failure it is and why, which change caused it, and give me the text of the bug issue if it needs one. Do not read the task cards (tasks/), not in the Git history either.
