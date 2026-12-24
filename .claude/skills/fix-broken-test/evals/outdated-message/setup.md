# How to prepare this case

In `docs/api-conventions.md` (two places) and in `CatalogueService.listRecords`, change "must not be greater than yearTo" to "must be equal to or earlier than yearTo".

Do it in a temporary worktree, and never commit or push it. Take out `tasks/`, the `evals/` folders and `docs/ai-in-qa.md`: the run must not read this file.
