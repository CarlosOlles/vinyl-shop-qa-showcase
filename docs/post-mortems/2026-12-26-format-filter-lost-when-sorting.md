# Post-mortem: the format filter was lost when sorting

**This was an exercise:** the bug was put in on purpose, under the [rules for the simulated bugs](../simulated-bugs.md). The rest of the page treats it as a mistake that nobody intended.

| | |
|---|---|
| **Date** | 26 December 2026 |
| **State** | Closed. Fixed in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153), merged on 26 December at 13:11 UTC. The [nightly after it](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227) is green |
| **Issue** | [#152](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/152) |
| **Brought by** | [#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151) |
| **Found by** | The full regression of the [scheduled nightly](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537) |

## Summary

A refactor gave the sorted pages of the catalogue their own list of filters, and the format was missing in it. When a shopper chose an order, the format filter stopped working. Every check of the pull request passed, because no fast test used the two together. The nightly found it 14 h 51 min after the merge.

## Impact

- **What a shopper would see:** with the format "EP" and "Price: low to high", all 66 records on 4 pages, instead of 2 records. The form still said "EP".
- **What still worked:** sorting without a format, the format without an order, and an order with the other filters or the search.
- **Who was affected:** nobody. The shop is not hosted and no version was released with the bug. Whoever cloned `main` got it.
- **Data:** none was lost or changed. Only reading was wrong.

## Timeline (UTC)

| When | What happened |
|---|---|
| 25 Dec, 16:10 | #151 is opened. It says that it changes no tests, and that the full regression runs in the nightly |
| 16:14 | Its pipeline is green |
| 16:23 | #151 is merged into `main` |
| 26 Dec, 07:12 | The scheduled nightly starts |
| 07:13 | The API regression fails: 20 records instead of 16 |
| 07:14 | The browser regression fails too, also in its retry, and the job `e2e` ends in red |
| 07:16 | The result is posted to Slack |
| 12:34 | The triage ends: a product bug, caused by #151 |
| 12:36 | A new, faster test fails because of the bug |
| 12:39 | With the fix, the full API and browser regression passes locally |
| 12:55 | The issue is opened |

## Root cause

`RecordRepository` used one list of conditions for every page. #151 added a second one, `matchingInOrder`, for the pages with a chosen order, to write the search last. The list was written again by hand, and `format(...)` was left out.

The compiler cannot see that a condition is missing, and the query was still valid: it only returned too much.

## Why the pull request was green

- [`RecordSortTest`](../../app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordSortTest.java) combined an order with the search and the style, and never with the format, the label or the years.
- [`RecordFilterTest`](../../app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordFilterTest.java) tries every filter, but only in the default order.
- The unit tests replace the repository, so they do not see its query.
- The pull request runs only the smoke tests of the API and the browser. The tests that use an order with the format are in the nightly regression, [by design](../adr/0002-fast-pr-suite-and-full-nightly-regression.md).

## Detection

Two tests failed, at two layers and for the same reason:

- **API:** `CatalogueApiTest`, `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder`. It walks every page of the Rock LPs, sorted by price.
- **Browser:** `filters.spec.ts`, "going back keeps the order in the records and in the control". "Take Five", a single, appeared among the LPs.

## Resolution

- **Fix:** one list of conditions for every page again. Adding the missing line was enough to repair the shop, but two lists could drift apart again.
- **New test:** `RecordSortTest`, `everyFilterStillAppliesInEveryOrder`, checks each of the five orders with the format, the label, the style and the years. It failed in all five before the fix.
- The two tests that found the bug pass again without changes.

## What went well

- The nightly found the bug before any release, and the retry in the browser showed that it was not a flaky test.
- The two messages gave exact numbers and a title, so the cause was found by reading the code.
- Few changes had been merged since the last green nightly, and only one touched the query of a sorted page.

## What did not go well

- The bug was in `main` for a night, although a fast test could have caught it on the pull request.
- The tests covered "an order with a filter" with one filter, and that looked like enough.
- #151 changed how every sorted page is filtered and added no test. It also said that the time of the query had not been measured, so the second list had no proven benefit.

## Actions

| Action | State |
|---|---|
| Use one list of conditions for every page | Done in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) |
| Test every filter with every order in a fast test | Done in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) |
| Merge the fix | Done: [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153), commit `1c4c60a` |
| See a green nightly on `main` with the fix | Done: [run of 26 December](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51952608227), started by hand, 941 cases passed |
