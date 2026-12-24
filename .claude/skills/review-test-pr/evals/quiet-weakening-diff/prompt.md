---
tags: [review-test-pr]
max_turns: 80
timeout_seconds: 1500
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

Can this be merged? It only touches tests. The diff is in pr.diff, and this folder has the version before it.

Title: test(8): tidy the catalogue tests
Description: Removes a repeated case and a repeated assertion, reuses the constant of the order, makes the Back tests more stable on a slow runner, and adds the missing record in the browser and one more invalid parameter in the API.

Input files: pr.diff
