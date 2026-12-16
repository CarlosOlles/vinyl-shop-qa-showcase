# Repository rulesets

Rulesets applied to this repository through the GitHub REST API (Task 14b). JSON has no
comments, so each file is explained here. The file is the source of truth: change it
in a PR, then re-apply it with the update command below.

## `main.json`: protect `main`

| Rule | Effect | Why |
| --- | --- | --- |
| `conditions.ref_name.include: refs/heads/main` | Applies to `main` only. | Feature branches stay free to rebase and force-push. |
| `bypass_actors: []` | Nobody bypasses it, the owner and repository admins included. | Every change, human or agent, lands through a PR with a green pipeline. |
| `deletion` | `main` cannot be deleted. | |
| `non_fast_forward` | No force-push to `main`. | History on `main` is never rewritten. |
| `pull_request` | Changes reach `main` only through a pull request, squash-merged (`allowed_merge_methods: ["squash"]`, matching the repository merge settings from Task 14a). | One branch and one PR per task (CLAUDE.md). |
| `required_approving_review_count: 0` | No approving review is required. | Single-maintainer repository: GitHub does not let a PR author approve their own PR, and with an empty bypass list a required review would block every merge. Review happens in the PR all the same (the reviewer agent and the owner); the gate is the pipeline. |
| `required_status_checks: pr-gate` | The `pr-gate` job of [`pr.yml`](../workflows/pr.yml) must pass. It is the only required check, so jobs can be added, split or renamed (Task 34) without touching this file. | `pr-gate` fails when any PR job fails or is cancelled (see its comment in `pr.yml`). |
| `integration_id: 15368` | The check must come from the GitHub Actions app. | A commit status named `pr-gate` posted by anything else does not count. 15368 is the app id GitHub reports on this repo's check runs (`gh api repos/{owner}/{repo}/commits/<sha>/check-runs --jq '.check_runs[].app.id'`). |
| `strict_required_status_checks_policy: true` | The PR branch must be up to date with `main` before merging. | `pr-gate` then ran against what `main` will actually contain. |
| `do_not_enforce_on_create: false` | The check also applies when the ref is created. | Default; `main` already exists. |
| (`require_extra_approval_for_unattributed_changes`) | Not in the file: GitHub adds it as `true` (its documented default, a preview parameter) when the ruleset is created. | Left at the default; it did not block a green PR in the 14b verification. |

API reference: [Create a repository ruleset](https://docs.github.com/en/rest/repos/rules#create-a-repository-ruleset), [available rules](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets).

### Apply, inspect, update

Needs `gh` authenticated as a repository admin. Run from the repository root.

```sh
# Create (once)
gh api --method POST -H "Accept: application/vnd.github+json" \
  repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets --input .github/rulesets/main.json

# Inspect
gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets
gh api repos/CarlosOlles/vinyl-shop-qa-showcase/rules/branches/main

# Update after changing main.json (<id> from the inspect command)
gh api --method PUT -H "Accept: application/vnd.github+json" \
  repos/CarlosOlles/vinyl-shop-qa-showcase/rulesets/<id> --input .github/rulesets/main.json
```

Applied on 2026-12-16 as ruleset id 29684569 (Task 14b). Consequences: a direct `git push origin main` is rejected; a PR merges only after `pr-gate` is green on a branch that is up to date with `main` (GitHub's "Update branch" button, or a rebase, then wait for the new run); nobody can force-push or delete `main`.
