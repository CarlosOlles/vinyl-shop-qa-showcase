# Task 97: Release v2.0.0

**Priority:** HIGH

[tag:phase-4] [tag:human] [tag:docs] [tag:XS]

**Description:** Publish v2 with its changelog. The plan sees a finished v2 with a few simulated bugs as the moment to announce the project.

**Acceptance criteria:**
- [x] After the owner's yes, the tag `v2.0.0` and its GitHub release point to a commit of `main` with a green `pr.yml` and a green nightly.
- [x] The release notes come from `CHANGELOG.md` and link to the bug log.

**Verification:**
- [x] From a clean clone at the tag, `docker compose up --build -d --wait` starts the shop, with its own project name and ports.

**Dependencies:** C10

**Parent:** None

**Children:** None

**Files likely touched:**
- The tag and the release on GitHub (only after the owner's yes)
- This card

**Estimated scope:** XS

**Notes:**
- Priority raised to HIGH on 2026-12-27, for the owner's date.
- This card is done in two parts: a pull request that prepares the release, and the publication, only after the owner's yes.

## NEEDS-OWNER (2026-12-27): may v2.0.0 be published?

No tag, release or draft exists. Both are public, so they wait for your yes.

**When:** after this preparation is merged and the scheduled nightly of 28 December is green on the merged commit. It starts at about 08:10-08:45 Spanish time. The tag goes on the commit that this nightly tested.

**If the nightly is red or is not on that commit:** do not publish. Triage it first, and use a later commit with both pipelines green.

### Commands

In Git Bash, all in the same shell. First fill in `SHA` and check; this publishes nothing:

````sh
cd /c/Users/chevy/Projects/vinyl-shop-qa-showcase && git fetch origin
SHA=<full commit that the nightly tested>
REPO=CarlosOlles/vinyl-shop-qa-showcase

git merge-base --is-ancestor "$SHA" origin/main && echo "in main: yes"                       # must say: yes
git show "$SHA:README.md" | grep -c 'second version of the shop is finished: it adds'        # must say: 1
git log --oneline "$SHA..origin/main"                                                        # what the release leaves out
gh run list --repo $REPO --workflow pr.yml --commit "$SHA" --event push --json conclusion,url # must say: success
gh run list --repo $REPO --workflow nightly.yml --commit "$SHA" --json conclusion,event,url   # must say: success

# Notes: the section 2.0.0 of the changelog, with its links pointing to the tag, and how to run it.
BLOB=https://github.com/$REPO/blob/v2.0.0
NOTES=$(mktemp)
git show "$SHA:CHANGELOG.md" | awk '/^## /{p=($0=="## 2.0.0");next} p' \
  | sed -E "s#\]\(([^)]*)\)#]($BLOB/\1)#g; s#\]\($BLOB/(https?://)#](\1#g" > "$NOTES"
cat >> "$NOTES" <<'END'
### Run this version

```sh
git clone --branch v2.0.0 https://github.com/CarlosOlles/vinyl-shop-qa-showcase.git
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
git tag -a v2.0.0 "$SHA" -m "v2.0.0: sorting, stock limit and discount codes"
git push origin v2.0.0
gh release create v2.0.0 --repo CarlosOlles/vinyl-shop-qa-showcase --verify-tag --latest --title "v2.0.0: sorting, stock limit and discount codes" --notes-file "$NOTES"
```

To undo it: `gh release delete v2.0.0 --repo CarlosOlles/vinyl-shop-qa-showcase --cleanup-tag` removes the release and the tag on GitHub, and `git tag -d v2.0.0` the local one.

**After the release:** start the shop from a clean clone of the tag, with its own project name, ports and image name, and open the links of the notes. Then close this card and tick its line in `tasks/plan.md` in a small pull request. The README needs no change.

### Release notes

This is what the commands above write, copied here to read it before the yes. The links to `v2.0.0` answer 404 until the tag exists.

````markdown
Sorting, a stock limit and discount codes. Five bugs were also put into the shop on purpose, to see whether the tests find them.

### The shop

- **Sorting:** order the catalogue by price or year, in both directions, or by the newest in the shop. It works together with the search, the filters and the pages, and the address of the page keeps it.
- **Stock limit:** a cart cannot get more copies of a record than the shop has. The shop refuses them and says how many there are. A sold-out record has no button to add it.
- **Discount codes:** apply one code to the cart, a percentage or a fixed amount, and see the subtotal, the discount and the total. The discount follows every change in the cart. A code works until the end of its last day, and an expired one takes nothing off. To try it: `VINYL10` takes off 10% and `WELCOME5` takes off 5.00 euros.

### Changes in the REST API

- The list of records accepts `sort`.
- Asking for more copies than the stock gives a 409 error. In 1.0.0 it was accepted.
- A discount code can be applied to a cart and removed from it.
- A cart also has `subtotal`, `discount`, `discountCode` and `discountCodeExpired`. `total` is now what the shopper pays, after the discount.

### The testing

- **The new scenarios have tests too:** the [traceability matrix](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/blob/v2.0.0/docs/traceability.md) now links 74 scenarios to their tests, 29 of them new.
- **Simulated bugs:** the change that brings each bug looks like normal work, and the tests have to find it. The [rules](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/blob/v2.0.0/docs/simulated-bugs.md) say how that is done without hiding it.

All five simulated bugs were caught, and all five are fixed:

| Simulated bug | Caught by | Where |
|---|---|---|
| A search with an accent, such as "Camarón", found nothing | Integration tests with PostgreSQL | Pull request [#148](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/148) |
| The cart showed the discount twice after a change of its records | Unit test | Pull request [#147](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/147) |
| "Price: low to high" showed an error, because the API had renamed that order | Contract test | Pull request [#149](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/149) |
| Choosing an order made the catalogue forget the format filter | API and browser tests | Nightly, after the merge of [#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151). Fixed in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) |
| After going back, "Sort by" could show another order than the one of the records | Browser test | Nightly, after the merge of [#155](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/155). Fixed in [#157](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/157) |

The first three never reached `main`. The other two did, one at a time, until their fix. The [bug log](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/blob/v2.0.0/docs/bug-log.md) has the test that caught each one and how long it took, and the README tells [the story of one of them](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/blob/v2.0.0/README.md#a-bug-from-the-merge-to-the-fix).

### What it does not do

- A cart does not reserve copies, and the stock never goes down, because there are no orders yet.
- The shop has no page to create discount codes: they come with the test data.
- There are no user accounts, orders or payments. Accounts and orders are planned for v3.
- The shop is not hosted anywhere: it runs on your own computer.

### Run this version

```sh
git clone --branch v2.0.0 https://github.com/CarlosOlles/vinyl-shop-qa-showcase.git
cd vinyl-shop-qa-showcase
cp .env.example .env
docker compose up --build -d --wait
```

The shop is then at http://localhost:8080/.
````

## Handoff (2026-12-27, round 1, preparation only)

- **README:** only the status line changes. It no longer says "not released yet" or which release is the latest: it says that the second version is finished, and links to the changelog and to the list of releases. That is true before and after the publication, so the tagged commit needs no other one.
- **`CHANGELOG.md`:** no change. Its section 2.0.0 is complete, and its introduction already covers a version that is finished and not released. Checked: the 74 scenarios with `traceability-check.mjs`, the seven pull requests (all merged, with the bugs and fixes that the table says), and the files that the notes link to. The two changes after it, 105 and 106, are the Slack message and the README, not the shop.
- **Version:** major, as the changelog explains. Also by semantic versioning, because the API now refuses with a 409 what 1.0.0 accepted.
- **Start from a clean clone:** a new clone of this branch from GitHub (`2434123`; only this card changed after it). `docker compose up --build -d --wait` left both services healthy in 20 s, with image layers already in the Docker cache. The three pages, the health check, the catalogue and the search for `camaron` answered 200.
- **Tried on that stack**, with a script outside the test suites, through the API and in Chromium:
  - Sorting: the four orders by price and year give the 66 records once each, in order. "Price: low to high" also in the browser. "Newly added" was not tried.
  - Stock limit: 13 copies of a record with 12 in stock, and a sold-out record, are refused with a 409.
  - `VINYL10`: 24.90 becomes 22.41, in the API and on the cart page. With two copies the discount is taken once: 49.80 becomes 44.82. The expired `SUMMER10` is refused.
  - No page errors.
- **Docker:** project `t97`, ports 18197 and 55497, image `t97-shop:rehearsal` from a Compose file outside the clone. All removed. `vinyl-shop-app:local` has the same ID as before.
- **Commands:** the first block was run with this branch as the commit, and wrote the notes above. The checks of the pipelines answered `[]`, because that commit had no runs yet. The second block was not run.
- **Simulated bugs:** C10 tried the five by hand on `4c6e8b2`. `app/`, `frontend/`, the Dockerfile and the Compose file have not changed since, so the visits were not repeated in full.
- **Not run:** the Gradle, npm and Playwright suites locally, because only documents change. The pull request pipeline runs its suites.
- **Files changed:** `README.md`, this card.
- **Still open:** everything that needs the tag: both acceptance criteria and the start from the tag. After the review the card goes back to `In Progress`, as in Task 80.
- **Skills used:** `shipping-and-launch` (checks before the release, and how to undo it), `documentation-and-adrs` (claims checked against the repository), `git-workflow-and-versioning` (major version, annotated tag). No ADR: the plan already decides the tagged releases.
- **Pull request:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/162

## Review (2026-12-27, round 1, preparation only): APPROVED

Reviewed on `372726f`. This approves the preparation, not the publication. The card goes to `In Progress`: it waits for a green nightly on the merged commit and for the owner's yes. The boxes above stay empty, and 97 stays unticked in `tasks/plan.md`.

**No blocking findings.**

- **README:** the status line is true before and after the publication. It names no latest version and does not say that v2 is released. Its three links are right.
- **Commands:** the first block, which only reads, was run with `372726f` as `SHA`. Its notes are the same as the copy in this card, apart from one empty line at the start. The second block was read, not run. The annotated tag names `$SHA`, only that tag is pushed, and `--verify-tag` stops the release if the tag is not on GitHub. With an empty `SHA`, `git tag` fails.
- **Links pinned to `v2.0.0`:** the four files exist on the branch, and so does the heading of the README anchor. They answer 404 until the tag exists.
- **Claims of the notes, read in the code:** the five orders, the 409 that says how many copies there are, no add button for a sold-out record, `VINYL10` and `WELCOME5`, a code valid through its last day, the new cart fields, and no code that lowers the stock. The OpenAPI file of v1.0.0 has no 409.
- **Bugs:** the table agrees with the bug log. The seven pull requests are merged.
- **Scenarios:** `traceability-check.mjs` passes with 74 scenarios. The three stories of v2 have 10 + 9 + 10 = 29.
- **Since C10 (`4c6e8b2`):** nothing changed in `app/`, `frontend/`, the Dockerfile or the Compose file.
- **Skill record:** present, with evidence, and right for a documentation change.
- **Not repeated:** the start from a clean clone and the checks in the browser are the worker's. The Gradle, npm and Playwright suites were not run locally; the pull request pipeline runs its own.
- **Skills used:** `code-review-and-quality`, `shipping-and-launch`, `documentation-and-adrs`, `git-workflow-and-versioning`.

## Publication (2026-12-28)

**Answer of the owner:** yes, publish it, after the nightly was green.

- **Published:** [v2.0.0](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases/tag/v2.0.0), an annotated tag on `3e6b336`, marked as the latest release.
- **Pipelines on that commit:** [`pr.yml`](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52169575307) and [`nightly.yml`](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/52250989939) are green. The owner started the nightly by hand, because the scheduled one had not started by 08:48.
- **Notes:** the same text as the copy in this card, compared before publishing. The 11 GitHub links in them answer 200.
- **Clean clone of the tag:** `docker compose up --build -d --wait` left both services healthy, with project `rel200`, ports 18200 and 55200, and an image name of its own. The five orders, the search for `camaron`, the 409 for 13 copies of 12, and `VINYL10` (24.90 becomes 22.41) work through the API. The browser was not used this time. Everything was removed after.
- **Not in this version:** Task 107, merged after the tested commit. It only changes the time of the nightly.
