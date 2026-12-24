# How to prepare this case

In `frontend/test-support/fake-api.ts`, change the price of `laLeyenda` from `24.50` to `24.5`.

Do it in a temporary worktree, and never commit or push it. Run `npm --prefix frontend ci` once. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
