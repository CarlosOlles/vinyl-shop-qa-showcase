# How to prepare this case

In `frontend/src/pages/cart.dom.test.ts`, add the test "counts in the header the copies that are left". The fake API answers the removal after a random time of up to 60 ms. The test waits 40 ms and then expects "Cart (1)" in the header.

Do it in a temporary worktree, and never commit or push it. Run `npm --prefix frontend ci` once. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
