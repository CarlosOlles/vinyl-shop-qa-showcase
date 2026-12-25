# Task 80: Release v1.0.0

**Priority:** LOW

[tag:phase-4] [tag:human] [tag:docs] [tag:XS]

**Description:** The plan asks for tagged releases with a changelog (section 8), and there is none. Tag v1 before v2 changes the shop, so that anybody can still see and run the simple version.

**Acceptance criteria:**
- [x] `CHANGELOG.md` exists and describes v1 for a reader who does not know the project.
- [x] After the owner's yes, the tag `v1.0.0` and its GitHub release point to a commit of `main` with a green `pr.yml`, from before the first change of behaviour of v2.
- [x] The README links to the release.

**Verification:**
- [x] From a clean clone at the tag, `docker compose up --build -d --wait` starts the shop, with its own project name and ports.
- [x] `pr-gate` is green.

**Dependencies:** C7

**Parent:** None

**Children:** None

**Files likely touched:**
- `CHANGELOG.md`, `README.md`
- The tag and the release on GitHub (only after the owner's yes)

**Estimated scope:** XS

**Notes:**
- Merge it before 81 and 83, or tag the last commit before them.

## NEEDS-OWNER (2026-12-25): may the tag and the release be created?

No tag, release or draft exists. Both are public, so they wait for your yes.

**Question:** once the pull request of this card is merged, may `v1.0.0` be created on `main`, with the title `v1.0.0: the simple shop` and the notes made by the commands below?

**When?**

| Option | Consequence |
|---|---|
| A. After 98 and 99 are merged (recommended) | v1 comes out without the two known bugs. 81 and 83 wait a little longer |
| B. As soon as this pull request is merged | 81 and 83 can start earlier. The notes must then name each bug that is not fixed yet: the catalogue is cut on a narrow screen with large text (98), and Back can lose the place in the list (99) |

Either way, the tag goes before 81 and 83.

### Commands

In Git Bash, all in the same shell. First prepare and check; this publishes nothing:

````sh
cd /c/Users/chevy/Projects/vinyl-shop-qa-showcase && git fetch origin
SHA=$(git rev-parse origin/main)
git log --oneline "$SHA" | grep -E '\((81|83)\)' && echo "STOP: v2 has started, choose the commit before it"
gh run list --workflow pr.yml --commit "$SHA" --event push --json conclusion --jq '.[0].conclusion'   # must say: success

# Notes: the section 1.0.0 of the changelog, with its links pointing to the tag, and how to run it.
BLOB=https://github.com/CarlosOlles/vinyl-shop-qa-showcase/blob/v1.0.0
NOTES=$(mktemp)
git show "$SHA:CHANGELOG.md" | awk '/^## /{p=($0=="## 1.0.0");next} p' \
  | sed -E "s#\]\(([^)]*)\)#]($BLOB/\1)#g; s#\]\($BLOB/(https?://)#](\1#g" > "$NOTES"
cat >> "$NOTES" <<'END'

### Run this version

```sh
git clone --branch v1.0.0 https://github.com/CarlosOlles/vinyl-shop-qa-showcase.git
cd vinyl-shop-qa-showcase
cp .env.example .env
docker compose up --build -d --wait
```

The shop is then at http://localhost:8080/.
END
cat "$NOTES"   # read it before going on
````

Then, only after the owner's yes:

```sh
git tag -a v1.0.0 "$SHA" -m "v1.0.0: the simple shop"
git push origin v1.0.0
gh release create v1.0.0 --repo CarlosOlles/vinyl-shop-qa-showcase --verify-tag --title "v1.0.0: the simple shop" --notes-file "$NOTES"
```

To undo it: `gh release delete v1.0.0 --cleanup-tag` removes the release and the tag on GitHub, and `git tag -d v1.0.0` the local one.

**After the release:** repeat the start from a clean clone, now at the tag, and open the links of the notes. Then close the card and tick its line in `tasks/plan.md` in a small pull request, because the tag can only exist after this one is merged.

## Handoff (2026-12-25, round 1)

- **`CHANGELOG.md`:** what v1 is, for a reader who does not know the project: the shop, the testing, and what it does not do. It has no date, because the day of the tag is not known yet; the release shows it. It does not name the bugs of 98 and 99, which may be fixed before the tag (see option B).
- **README link:** it goes to the list of releases, not to `releases/tag/v1.0.0`. Checked today: the list answers 200 with no release in it, and the address of the tag answers 404. The list will also be right for v2. Until the release exists it is empty.
- **Start from a clean clone:** `docker compose up --build -d --wait` on a new clone of this branch from GitHub (`5523fe6`; only documents changed after it) left both services healthy in 49 s, with some image layers already in the Docker cache. The three pages, the health check, the catalogue (66 records), the search for `camaron` and the filter values answered 200. Project `t80`, ports 18180 and 55480, all removed afterwards. A Compose file outside the clone gave the image its own name, so that `vinyl-shop-app:local`, which another agent was using, did not change.
- **Claims checked:** the cart accepted a sold-out record, and 5 copies of a record with 1 in stock. `traceability-check.mjs` confirms the 45 scenarios. The rest comes from the plan, the README and the code.
- **Commands:** the first block was run with this branch as the commit, and the notes came out right. The second block was not run.
- **Not run:** the Gradle, npm and Playwright suites locally, because only documents change. The pull request pipeline runs its suites.
- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/128
- **Still open:** the tag and the release (second criterion), and the start from the tag (first verification).
- **Skills used:** `git-workflow-and-versioning` (annotated tag, changelog written for readers), `documentation-and-adrs` (claims checked against the code), `shipping-and-launch` (checks before the release, and how to undo it). No ADR: the plan already decides the tagged releases.

## Review (2026-12-25): the documents are approved

No blocking findings in `CHANGELOG.md` and `README.md`. The pull request merges now, because the tag needs them in `main`. The card stays in `In Progress` until the owner answers and the release exists.

## Released (2026-12-25)

- **Owner's answer:** yes ("hazlo todo"), after 98 and 99 were merged (option A).
- **Release:** [v1.0.0](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases/tag/v1.0.0), an annotated tag on `a4f4ff1`. The run of `pr.yml` on that commit passed.
- **Start from a clean clone of the tag:** `docker compose up --build -d --wait` left both services healthy. The three pages, the health check, the catalogue (66 records) and the search for `camaron` answered 200. Project `rel100`, removed.
- **Links of the notes:** the five to the repository and the one to the test report answered 200.
