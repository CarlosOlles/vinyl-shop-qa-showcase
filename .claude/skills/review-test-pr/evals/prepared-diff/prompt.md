---
tags: [review-test-pr]
max_turns: 80
timeout_seconds: 1500
allowed_tools: [Read, Glob, Grep, Skill, Bash]
---

Review the tests of this pull request before we merge it. It is not on GitHub: the diff is in pr.diff, and this folder has the version before it.

Title: test(12): cover removing records from the cart
Description: Adds browser tests for removing a record and for wrong quantities, and one unit test. Moves the test of the "Added" message next to its component.

Input files: pr.diff
