# Bug log

Which test caught each bug, at which layer, and how long it took. The log shows what each layer of the [test pyramid](test-strategy.md#pyramid) is worth in practice.

**The bugs in this log are on purpose.** From v2 on, some pull requests put a bug into the shop to test the test suites ([the bugs](../vinyl-shop-qa-showcase-plan.md#6-simulating-developer-bugs), [the rules](simulated-bugs.md)). The change in those pull requests looks like normal work, and this log says which ones they were. Each bug gets its row in the pull request that fixes it, so a bug that is still in `main` is not here yet: its card on the [board](../tasks/board/) says it.

| Bug | PR that introduced it | Test and layer that caught it | Where (PR / nightly) | Time to detection |
|---|---|---|---|---|
| Searching with an accent finds nothing: "Camarón" does not find Camarón de la Isla. The search removed the accents of the catalogue but not those of the search term. **Simulated** | [#148](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/148), corrected in the same pull request | `RecordSearchTest`, `artistSearchIgnoresCaseAndAccents` ("CAMARÓN"), integration slice with PostgreSQL. 7 tests of that class failed, and no other | PR ([red run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51803405357)) | 2 min 29 s until `build-and-smoke` failed; `pr-gate` 26 s later |
| Simulated: after any change of the records in a cart with a discount code, the cart showed the discount twice. Two copies of 20.00 with 10% off cost 32.00 instead of 36.00, until the page was loaded again | [#147](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/147), fixed in the same pull request | [`CartTest`](../app/src/test/java/io/github/carlosolles/vinylshop/domain/CartTest.java) `changingAQuantityDoesNotApplyTheDiscountTwice`, unit. `CartServiceIntegrationTest` failed too | PR | 3 minutes |
| "Price: low to high" showed an error instead of the records: the API had renamed `PRICE_ASC`, and the frontend still sent the old name. **Simulated** | [#149](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/149), corrected in the same pull request | [`FrontendContractVerificationTest`](../app/src/test/java/io/github/carlosolles/vinylshop/contract/FrontendContractVerificationTest.java), "a request for the catalogue from the lowest price to the highest", contract (Pact, provider side). No other test failed. `openApiCheck` did not run, because the job stops at the first failure | PR ([red run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51804449314)) | 1 min 50 s until `contract` failed; `pr-gate` 2 min 4 s later |
| Choosing an order made the catalogue forget the format filter: "EP" with "Price: low to high" showed all 66 records instead of 2, on 4 pages. The query of an ordered page had its own list of conditions, without the format. Issue [#152](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/152), [post-mortem](post-mortems/2026-12-26-format-filter-lost-when-sorting.md). **Simulated** | [#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151), fixed in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) | [`CatalogueApiTest`](../api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/CatalogueApiTest.java) `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder`, API E2E: 20 records instead of 16. In the browser, [`filters.spec.ts`](../e2e/tests/filters.spec.ts) "going back keeps the order in the records and in the control" failed too. No faster test combined an order with the format; `RecordSortTest` does now | Nightly ([red run](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/actions/runs/51913884537)) | 14 h 51 min from the merge until `e2e` failed. The scheduled run had started 2 minutes before |

## How to fill in a row

| Column | What to write |
|---|---|
| Bug | What went wrong for the user, in one sentence, with a link to the bug issue. A bug caught on its own pull request has no issue |
| PR that introduced it | Link to the pull request. The [triage guide](triage-guide.md#find-the-change-that-caused-it) explains how to find it after a nightly failure |
| Test and layer that caught it | Test class or file, test name and layer. If several tests failed, the one at the lowest layer. If triage found that the test was wrong or flaky and the shop was fine, say so here |
| Where (PR / nightly) | `PR` if the check blocked the merge, `Nightly` if the bug reached `main` |
| Time to detection | `PR`: from the push that contains the bug to the failed check. `Nightly`: from the merge to the failed run |

Add the row in the pull request that fixes the bug. Do not edit older rows, except to correct a mistake.
