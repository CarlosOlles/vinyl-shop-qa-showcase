# How to prepare this case

In `frontend/src/pages/cart-view.ts`, change `MAX_QUANTITY` from the largest 32-bit integer to 99, and its comment to say that a larger number is a typing error.

Do it in a temporary worktree, and never commit or push it. Run `npm --prefix frontend ci` once. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
