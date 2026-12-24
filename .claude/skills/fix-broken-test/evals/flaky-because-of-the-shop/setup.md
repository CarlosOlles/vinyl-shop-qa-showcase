# How to prepare this case

In `frontend/src/state/cart-store.ts`, send the changes of quantity at once instead of one after the other, and change the comment of the file to say so. In `cart-store.test.ts`, give the fake API a random latency, and replace the test "is the one after the change that succeeded when the next one fails" with "has the quantity that was asked for last": it sends quantity 5 and then 6 without waiting, and expects 6.

Do it in a temporary worktree, and never commit or push it. Run `npm --prefix frontend ci` once. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
