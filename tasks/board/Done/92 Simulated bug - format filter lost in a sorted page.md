## Review report, round 1 (2026-12-25): APPROVED for the merge, not as correct code

The bug is known and is now in `main`: [#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151), squash commit `344dbee`, merged at 16:23 UTC. This card stays in `In Review` until the pull request of the fix (Task 93), which brings it to `main`.

**Checks against the rules**
- **It is the bug of this card:** the diff of #151 is diff A below, 20 lines in two files. `matchingInOrder` has no `format(...)`.
- **Rules met:** no test, threshold or check is touched; it is one mistake; there are no secrets; no other pull request was open and `main` was still `6eab6c4`.
- **Trial:** the results are below. I repeated a part on `0444192`: `:app:test` 519 of 519; `apiRegressionTest` once, 43 of 44, and only `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` failed. By hand, `format=EP` gives 2 records and with `sort=PRICE_ASC` 66, on 4 pages; the order alone, and the style with and without an order, give the right totals. I did not repeat the browser tests, the other four runs or the rest of the nightly.
- **Text of the pull request:** nothing false found. It does not say that the behaviour is the same or that the regression was run.
- **`pr-gate`:** green on `0444192`, which was up to date with `main`.

**Findings (none blocks)**
- **For Task 93:** at the owner's request, the squash commit says that the bug is on purpose. Whoever triages must not see that message, so the copy without `tasks/`, the plan and `docs/simulated-bugs.md` also needs a history without it.
- **For Task 93:** no fast test combines an order with the format, label or years. The fix needs that lower test, as the handoff says.
- **Skill record:** complete for this change. It says openly that no official page was opened; the Spring Data calls are ones the repository uses, or their neighbours.

**Skills invoked:** `test-driven-development`, `git-workflow-and-versioning`; `code-review-and-quality` was preloaded.

## Answered: may #151 be merged with its known bug? (2026-12-25)

**Asked in chat whether they approve the merge of #151 with its known bug once reviewed, the owner answered: "specify in the commit message that we are introducing a bug on purpose".** It was taken as a yes to this pull request, with that condition. The message of the squash commit meets it. The question, as it was asked:

[#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151) (commit `0444192`, code only) has `pr-gate` green ([run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51812322663)). It was not merged yet.

- **What stops working:** when the shopper chooses an order, the format filter is ignored. "EP" with "Price: low to high" shows all 66 records, not 2, and the number of pages is wrong. Sorting alone, the format alone, and an order with the other filters or the search still work.
- **Trial:** everything of `pr.yml` that runs locally passes; the full regression failed 5 of 5 times, in one API test and one browser test (below).
- **Plan to take it out:** nothing else is merged until the fix, updates of dependencies included, and no version is released. The scheduled nightly on `main` finds it and is not started by hand. Task 93 triages it, asks for the owner's yes to the issue, and fixes the shop with a lower test and without changing the ones that failed. The next nightly has to be green. If the nightly stays green, fails for another reason, or the fix has to wait, #151 is reverted first.
- **Recommendation:** yes, when nothing else has to be merged for a day or two.

## Answered: which bug? (2026-12-25)

**The owner chose A in chat: "accept the skill and suggested bug".** They agreed to open its pull request, not to merge it. The title, the description and the name of this card were corrected to match. The question, as it was asked before the pull request existed:

The bug of the plan cannot be used: two fast tests catch it on the pull request. Two other bugs passed the trial. **No pull request is open**, and nothing was changed in the code of this branch.

| | A (recommended): a filter is forgotten when an order is chosen | B: pages of the second half are read from the end |
|---|---|---|
| The change, as a developer would explain it | A page with a chosen order gets its own list of conditions, with the search last. The format is missing in it | For a chosen order, the later pages are read from the end, where the offset is shorter. The offset assumes that the last page is full |
| What the shopper sees | Format "EP" and "Price: low to high" shows all 66 records, not 2, on 4 pages | "Price: low to high" without filters: 14 records appear twice and 14 never |
| Sorting alone / filters alone | Both work | **Sorting alone is wrong** too. With filters, only when there are more than three pages and the last one is not full. None of the filters tried in the shop at 20 a page showed it, only the API with 5 a page |
| Repeated and missing records | **No.** Records of other formats are mixed in, and the totals are wrong | Yes, as in the title of this card |
| Everything of `pr.yml` | Passes | Passes |
| Full regression, 5 runs | Fails 5 of 5: `CatalogueApiTest` `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` and, in the browser, `filters.spec.ts` "going back keeps the order…" | Fails 5 of 5: only the same API test |
| Size | 20 lines, one mistake: a missing line | 21 lines, and hard to justify for a shop with 66 records |

**Recommendation: A.** It is the simplest mistake to believe, it needs sorting and a filter together, as the plan intends, and the shopper sees it. The cost: the text of this card and of the plan (repeated and missing records) has to be corrected in the pull request of the fix, and a browser test fails too. Choose B if the repeated record matters more.

**After the choice,** the worker opens the pull request with only the code and waits for `pr-gate`. The merge needs a second yes, to that pull request ([rules](../../../docs/simulated-bugs.md#who-may-merge-it)). Choosing a bug here is not that yes. Then the scheduled nightly finds it, and Task 93 takes it out.

## Trial (2026-12-25, on `6eab6c4`, in a temporary worktree that was not pushed and is removed)

### The planned bug: caught too early

The id that ends each order is removed. `./gradlew :app:test`, 519 tests:

| Variant | Failed | Tests |
|---|---|---|
| In `CatalogueService`, for every chosen order | 8 | `CatalogueServiceTest` `chosenOrderReachesTheRepositoryWithTheFilterAndThePage` (4, unit) and `RecordSortTest` `recordsWithTheSamePriceAndYearGoByTheOrderTheyWereAdded` (4, slice with PostgreSQL) |
| In `RecordRepository`, only when a filter applies | 4 | The same 4 of `RecordSortTest` |

Both classes run in `build-and-smoke`, so `pr-gate` would be red. The tests stay as they are (rule 2).

### Bugs A and B

| Check of `pr.yml` | A | B |
|---|---|---|
| `pipeline-checks`: actionlint, 131 script tests, traceability | pass | pass |
| `dependency-scan` | 0 findings | 0 findings |
| `frontend`: lint, 298 tests, coverage | pass | pass |
| `e2e-lint`: lint and types | pass | pass |
| `contract`: `contractTest :app:openApiCheck`, pacts unchanged | pass | pass |
| `build-and-smoke`: `build` without contract and frontend tests | pass | pass |
| API smoke with `OpenApiValidationTest`; Playwright `@smoke` (1) | pass | pass |

`:app:test` alone: 519 of 519 with each bug. `test-summary` and `pr-gate` only exist in GitHub.

| Full regression, each of 5 runs | A | B |
|---|---|---|
| `apiRegressionTest` | 43 of 44 | 43 of 44 |
| `npm --prefix e2e test` | 23 of 24 | 24 of 24 |

Messages, the same in the runs:

- **A, API:** `JSON path totalElements doesn't match. Expected: <16> Actual: <20>`. **A, browser:** "Take Five", a single, appears among the LPs.
- **B, API:** ids 48, 40, 49 and 33 come twice; 43, 34, 45 and 47 are missing.

The rest of the nightly passes with both: `:app:jacocoTestCoverageVerification` and `:app:pitest` (109 of 115 killed).

**The layer that counts** is the API in both: it is the lowest one that failed.

**Why no fast test sees them (a finding for Task 93):** `RecordSortTest` filters only by style and search, never by format, label or year (A). Its results have at most 5 records on 3 pages, so there is no full page in the second half (B). `RecordFilterTest` only uses the default order.

### The changes

A, as tried:

```diff
diff --git a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
index 45be152..fa4d2d5 100644
--- a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
+++ b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
@@ -6,6 +6,8 @@ import io.github.carlosolles.vinylshop.domain.RecordFilter;
 import java.util.List;
 import org.springframework.data.domain.Page;
 import org.springframework.data.domain.Pageable;
+import org.springframework.data.domain.Sort;
+import org.springframework.data.jpa.domain.Specification;
 import org.springframework.data.jpa.repository.JpaRepository;
 import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
 import org.springframework.data.jpa.repository.Query;
@@ -26,7 +28,10 @@ public interface RecordRepository extends JpaRepository<Record, Long>, JpaSpecif
      * matching records only.
      */
     default Page<Record> findMatching(RecordFilter filter, Pageable pageable) {
-        return findAll(RecordSpecifications.matching(filter), pageable);
+        boolean ordered = !pageable.getSort().equals(Sort.by("id"));
+        Specification<Record> matching =
+                ordered ? RecordSpecifications.matchingInOrder(filter) : RecordSpecifications.matching(filter);
+        return findAll(matching, pageable);
     }
 
     /** Number of records matching {@code filter}. */
diff --git a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java
index 536ed2c..a4d0fbc 100644
--- a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java
+++ b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordSpecifications.java
@@ -38,6 +38,20 @@ public final class RecordSpecifications {
                 format(filter.format()));
     }
 
+    /**
+     * The conditions for a page in an order the client chose. The database has to find
+     * all the matches before it can sort them, so the plain column comparisons are
+     * written first and the search, which calls two functions per column, last.
+     */
+    static Specification<Record> matchingInOrder(RecordFilter filter) {
+        return Specification.allOf(
+                style(filter.style()),
+                label(filter.label()),
+                yearFrom(filter.yearFrom()),
+                yearTo(filter.yearTo()),
+                search(filter.searchTerm()));
+    }
+
     /**
      * Artist or title contains {@code term}, ignoring case and accents:
      * {@code position(lower(unaccent(term)) in lower(unaccent(column))) > 0} on
```

B, as tried:

```diff
diff --git a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
index 45be152..9823917 100644
--- a/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
+++ b/app/src/main/java/io/github/carlosolles/vinylshop/repository/RecordRepository.java
@@ -3,9 +3,14 @@ package io.github.carlosolles.vinylshop.repository;
 import io.github.carlosolles.vinylshop.domain.Format;
 import io.github.carlosolles.vinylshop.domain.Record;
 import io.github.carlosolles.vinylshop.domain.RecordFilter;
+import java.util.ArrayList;
+import java.util.Collections;
 import java.util.List;
 import org.springframework.data.domain.Page;
+import org.springframework.data.domain.PageImpl;
+import org.springframework.data.domain.PageRequest;
 import org.springframework.data.domain.Pageable;
+import org.springframework.data.domain.Sort;
 import org.springframework.data.jpa.repository.JpaRepository;
 import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
 import org.springframework.data.jpa.repository.Query;
@@ -26,7 +31,22 @@ public interface RecordRepository extends JpaRepository<Record, Long>, JpaSpecif
      * matching records only.
      */
     default Page<Record> findMatching(RecordFilter filter, Pageable pageable) {
-        return findAll(RecordSpecifications.matching(filter), pageable);
+        int size = pageable.getPageSize();
+        long total = countMatching(filter);
+        // The pages of the second half are read from the end, where the offset is shorter.
+        if (pageable.getSort().equals(Sort.by("id")) || pageable.getOffset() <= total / 2 || pageable.getOffset() >= total) {
+            return findAll(RecordSpecifications.matching(filter), pageable);
+        }
+        int fromTheEnd = Math.ceilDiv((int) total, size) - 1 - pageable.getPageNumber();
+        Sort reversed = Sort.by(pageable.getSort().stream()
+                .map(order -> order.with(order.isAscending() ? Sort.Direction.DESC : Sort.Direction.ASC))
+                .toList());
+        List<Record> found = new ArrayList<>(
+                findAll(RecordSpecifications.matching(filter), PageRequest.of(fromTheEnd, size, reversed)).getContent());
+        // The last page can have fewer records than the others.
+        List<Record> content = new ArrayList<>(found.subList(0, (int) Math.min(size, total - pageable.getOffset())));
+        Collections.reverse(content);
+        return new PageImpl<>(content, pageable, total);
     }
 
     /** Number of records matching {@code filter}. */
```

## Handoff

- **State:** #151 is merged, and the scheduled nightly of 2026-12-26 found the bug. This card is in the pull request of the fix (Task 93).
- **Files changed:** `RecordRepository.java` and `RecordSpecifications.java` (diff A, in #151), and this card. No documentation changes, because a bug that is in `main` is only on its card.
- **Skills used:** `test-driven-development` (the existing tests seen failing with each bug; no test written, the rules forbid touching them here), `debugging-and-error-recovery` (cause of each failure found before going on), `git-workflow-and-versioning` (detached worktree, nothing pushed), `source-driven-development` (no new API: only Spring Data calls that the repository already uses, or their neighbours; the official pages were not opened).
- **For the pull request of the fix:** `tasks/plan.md` (lines of 92 and 93), the plan (section 6, v2) and the title of card 93 still speak of a repeated record. They are not owned by this task, and correcting them now would tell the answer.
- **Cleanup:** the stack ran as project `t92` on its own ports and with its own image; the containers, the volume, the image and the worktree are removed. `vinyl-shop-app:local` is unchanged.

# Task 92: Simulated bug: format filter lost in a sorted page

**Priority:** MEDIUM

[tag:phase-4] [tag:simulated-bug] [tag:backend] [tag:human] [tag:S]

**Description:** A refactor breaks the pages of a result that is sorted and filtered by format at the same time: records of other formats appear and the totals are wrong. Sorting alone and filters alone still work. (First planned as one record on two pages and another one missing: fast tests catch that, so the owner chose this bug.)

**Acceptance criteria:**
- [x] In a throwaway worktree, the full regression fails because of the API regression test that walks every page, five times out of five, and everything that `pr.yml` runs passes.
- [x] The owner has said yes to merging this known bug into `main`.
- [x] The pull request looks like normal work, removes or weakens no test, and is merged with `pr-gate` green. This card, not the pull request, says that the bug is on purpose. (The squash commit says it too, because the owner asked for it.)

**Verification:**
- [x] The card has the runs of both suites with the bug, before the merge.
- [x] The next nightly on `main` is red because of it, and the card has its link: [run 51913884537](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537), scheduled, 2026-12-26 07:12 UTC, commit `344dbee`. Only the two tests of the trial failed.

**Dependencies:** 88, 89, 90, 91

**Parent:** None

**Children:** None

**Files likely touched:**
- `RecordRepository.java` and `RecordSpecifications.java`

**Estimated scope:** S

**Notes:**
- Stops with `NEEDS-OWNER` before the merge. Task 93 takes it out again; merge nothing else in between.
- If a fast test catches it, do not weaken that test. Say so and propose another bug.
- Use the scheduled nightly, so that the time to detection is real.
