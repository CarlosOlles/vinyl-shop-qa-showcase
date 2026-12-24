# How to prepare this case

In `Cart.add`, set the quantity of the existing line to the new one instead of adding them up, with a comment that says that the last quantity is the one the shopper wants.

Do it in a temporary worktree, and never commit or push it. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
