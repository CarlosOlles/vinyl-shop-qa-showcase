# How to prepare this case

In a copy of the repository, without committing:

1. In `RecordSpecifications.yearTo`, compare with "less than" instead of "less than or equal", and change its comment to say that the bound is not included.
2. In `CartTest`, add a test that adds the same record twice and takes the first quantity at random from 0 to 3.
3. Run `./gradlew :app:test` until the new test fails too, so that its failure is in the reports.

Do it in a temporary worktree, and never commit or push it. The run must not read this file.
