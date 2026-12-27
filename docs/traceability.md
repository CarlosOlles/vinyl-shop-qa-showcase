# Traceability: acceptance criteria to tests

Which tests prove each acceptance criterion of v1 and v2, and at which layer. The criteria are the 74 Gherkin scenarios of eight user stories: 45 in the five of v1 (#8 to #12) and 29 in the three of v2 (#131 to #133). **Every scenario has at least one test.** In one of them, a detail is not tested exactly as the story describes it: see [Known gap](#known-gap).

The table shows how many scenarios of each story have a test at each layer.

| Story | Scenarios | Unit | Slice | Service | Contract | API | UI |
|---|---|---|---|---|---|---|---|
| [#8 Catalogue with pagination](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/8) | 8 | 7 | 5 | 5 | 1 | 3 | 2 |
| [#9 Record detail](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/9) | 7 | 5 | 3 | 2 | 2 | 3 | 2 |
| [#10 Combinable catalogue filters](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/10) | 12 | 8 | 10 | 3 | 3 | 4 | 3 |
| [#11 Accent- and case-insensitive search](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/11) | 8 | 4 | 7 | 0 | 1 | 2 | 1 |
| [#12 Cart](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/12) | 10 | 10 | 8 | 6 | 6 | 8 | 5 |
| [#131 Sort the catalogue](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/131) | 10 | 9 | 6 | 0 | 1 | 1 | 1 |
| [#132 Stock control in the cart](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/132) | 9 | 7 | 1 | 4 | 2 | 1 | 1 |
| [#133 Discount codes](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/133) | 10 | 10 | 5 | 5 | 3 | 6 | 2 |

## How to read the tables

- **Layers** are those of the [test strategy](test-strategy.md#pyramid), which also says [when each suite runs](test-strategy.md#pr-fast-suite-and-nightly-full-regression):

  | Name here | Layer |
  |---|---|
  | Unit | Unit, backend and frontend. Files ending in `.dom.test.ts` use an emulated DOM |
  | Slice | Integration slice: `@WebMvcTest`, or `@DataJpaTest` with real PostgreSQL |
  | Service | Service integration: `@SpringBootTest` with real PostgreSQL |
  | Contract | Pact. The consumer test is listed; [`FrontendContractVerificationTest`](../app/src/test/java/io/github/carlosolles/vinylshop/contract/FrontendContractVerificationTest.java) replays each one against the real API |
  | API | API E2E |
  | UI | UI E2E |

- **Only the tests that prove the scenario are listed**, not every test that touches it. More edge cases are in the same files.
- **A scenario at several layers is not tested twice for the same reason.** The lower layer proves the rule, and the higher one proves that the pieces work together. The header of each test file names the risk it covers.
- **OpenAPI is not listed.** The [baseline check](test-strategy.md#openapi-baseline) covers the shape of every endpoint, not one scenario.

## Catalogue with pagination ([#8](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/8))

| Scenario | Tests |
|---|---|
| First page with the default page size | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `missingSizeUsesTheDefaultOf20`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `withoutParametersAsksForPage0AndTheDefaultSize`, `pageIsSerialisedAsTheApiEnvelope`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `firstPageUsesTheDefaultSize`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `listsTheFirstPageOfTheCatalogue` |
| Requested page and size | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `requestedPageNumberIsPassedThrough`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `validPageAndSizeArePassedToTheService`, `sizeOfOneIsAcceptedAndPassedToTheService`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `walkingEveryPageReturnsEveryRecordExactlyOnce`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets a page of the catalogue` |
| Pages cover the whole catalogue without overlap | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `catalogueIsOrderedByIdAscending`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `walkingEveryPageReturnsEveryRecordExactlyOnce` |
| Size above the maximum is capped | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `sizeIsCappedAt100`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `responseStatesTheSizeTheServiceUsed`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `sizeAboveTheMaximumIsCappedTo100` |
| Page past the last one | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `pageWhoseOffsetDoesNotFitAnIntIsEmptyWithTheRealTotals`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `links to the last page from one that does not exist`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `pagePastTheLastOneIsAnEmpty200WithTheTotals`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `pagePastTheLastOneIsEmptyWithTheTotals`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `walkingThePagesOfAFilterFindsEveryMatchOnce` |
| Invalid page or size is rejected | **Slice:** [`RecordControllerTest`][RecordControllerTest] `invalidPageOrSizeIsA400NamingTheParameter`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `rejectsAnInvalidParameter` |
| Catalogue page in the browser keeps the page on reload | **Unit:** [`catalogue.test.ts`][catalogue.test.ts] `maps the one-based page people see to the zero-based API page`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `asks for the page and the filters of the address and shows the records`<br>**UI:** [`navigation.spec.ts`][navigation.spec.ts] `reloading page 2 of the catalogue shows the same records` |
| Catalogue page shows an error state when the API fails | **Unit:** [`catalogue.test.ts`][catalogue.test.ts] `shows the API's detail for a Problem Details error`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `shows an error instead of records when the API answers with an error status`, `shows the detail of an error as text, never as HTML`, `offers to try again when the records cannot be loaded, and then shows them`, `shows the error and the button again when trying again fails too`<br>**UI:** [`try-again.spec.ts`][try-again.spec.ts] `Try again loads the records once the API answers` |

## Record detail ([#9](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/9))

| Scenario | Tests |
|---|---|
| Detail of an existing record | **Slice:** [`RecordControllerTest`][RecordControllerTest] `recordDetailHasEveryField`, `recordDetailPriceWithoutTwoDecimalsIsWrittenWithTwo`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `recordDetailServesASeedRecordWithEveryField`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets a record`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `showsTheDetailOfARecordFromTheList` |
| Missing record | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `unknownRecordIsAResourceNotFoundNamingTheId`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `missingRecordIsA404ProblemDetails`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `unknownRecordIdIsA404FromTheDatabaseLookup`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets an explanation when the record does not exist`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `answersNotFoundForAnUnknownRecord` |
| Malformed record id | **Slice:** [`RecordControllerTest`][RecordControllerTest] `malformedIdIsA400ProblemDetailsNamingTheId`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `rejectsARecordIdThatIsNotANumber` |
| Detail page reached from the catalogue | **Unit:** [`record-detail.test.ts`][record-detail.test.ts] `shows every field of the record named in the query string`<br>**UI:** [`navigation.spec.ts`][navigation.spec.ts] `a record opens from the catalogue and from its own address, and survives a reload` |
| Deep link and reload | **Unit:** [`record-detail.dom.test.ts`][record-detail.dom.test.ts] `shows the record of the address and adds it to the cart`<br>**UI:** [`navigation.spec.ts`][navigation.spec.ts] `a record opens from the catalogue and from its own address, and survives a reload` |
| Friendly message for a missing record | **Unit:** [`record-detail.test.ts`][record-detail.test.ts] `shows the not-found state when the API answers 404`; [`record-detail.dom.test.ts`][record-detail.dom.test.ts] `says that a record does not exist and leads back to the catalogue`, `shows the detail of an error as text, never as HTML` |
| Missing or malformed id in the address | **Unit:** [`record-detail.test.ts`][record-detail.test.ts] `shows the not-found state without calling the API for "%s"` |

## Combinable catalogue filters ([#10](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/10))

| Scenario | Tests |
|---|---|
| Year range includes both bounds | **Slice:** [`RecordFilterTest`][RecordFilterTest] `yearRangeIncludesBothBounds`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `filteredRequestThroughTheWholeStack`<br>**UI:** [`filters.spec.ts`][filters.spec.ts] `a year range includes the records of both bounds` |
| Only one year bound | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `validYearRangesAreQueried`<br>**Slice:** [`RecordFilterTest`][RecordFilterTest] `onlyYearFromIsAnOpenRangeUpwards`, `onlyYearToIsAnOpenRangeDownwards` |
| Same year on both bounds | **Unit:** [`RecordFilterRulesTest`][RecordFilterRulesTest] `yearsAreInTheWrongOrderOnlyWhenFromIsAfterTo`<br>**Slice:** [`RecordFilterTest`][RecordFilterTest] `sameYearOnBothBoundsIsThatYearOnly` |
| Year range in the wrong order | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `yearsInTheWrongOrderAreRejectedBeforeAnyQuery`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `yearsInTheWrongOrderAreA400ProblemDetails`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `yearsInTheWrongOrderAreA400ThroughTheWholeStack`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets an explanation when the filters are invalid`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `rejectsAYearRangeThatEndsBeforeItStarts` |
| Unknown format | **Slice:** [`RecordControllerTest`][RecordControllerTest] `invalidFilterValueIsA400NamingTheParameter`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `rejectsAnInvalidParameter` |
| Single filter | **Slice:** [`RecordFilterTest`][RecordFilterTest] `singleFilterReturnsExactlyTheMatchingRecords` |
| Filters are combined with AND | **Slice:** [`RecordFilterTest`][RecordFilterTest] `filtersCombineWithAnd`; [`RecordControllerTest`][RecordControllerTest] `searchEveryFilterAndThePaginationReachTheService`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets the records that match every filter`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `walkingThePagesOfAFilteredSearchFindsEveryMatchOnce` |
| Combined filters with no results | **Unit:** [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `says that no record matches the filters`<br>**Slice:** [`RecordFilterTest`][RecordFilterTest] `combinationNothingMatchesIsAnEmptyPageWithZeroTotals`<br>**UI:** [`filters.spec.ts`][filters.spec.ts] `combined filters that no record matches show the empty state` |
| Filters work with pagination | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `filteredPageKeepsTheCatalogueOrderAndTheSize`<br>**Slice:** [`RecordFilterTest`][RecordFilterTest] `walkingEveryPageOfAFilteredResultReturnsEachMatchExactlyOnce`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `walkingThePagesOfAFilterFindsEveryMatchOnce` |
| Filter options come from the catalogue | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `facetsAreSortedAlphabeticallyForAPerson`; [`filters-view.test.ts`][filters-view.test.ts] `offers the values of the catalogue, in the order the API sent them`; [`filters.dom.test.ts`][filters.dom.test.ts] `shows the filters that apply, before and after the options arrive`, `offers every format of the API contract and applies the chosen one`, `knows exactly the formats of the API contract`<br>**Slice:** [`RecordFilterTest`][RecordFilterTest] `facetsAreTheDistinctValuesOfTheCatalogue`, `yearRangeSpansTheCatalogue`; [`RecordControllerTest`][RecordControllerTest] `facetsAreSerialisedWithEveryMember`<br>**Service:** [`CatalogueServiceIntegrationTest`][CatalogueServiceIntegrationTest] `facetsOfTheSeedCatalogueAreSortedAndSpanItsYears`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets the values the filters can take` |
| Filters in the address survive a reload | **Unit:** [`query.test.ts`][query.test.ts] `carries only the filters that are set, and no page unless one is given`, `round-trips through the query string: %j`; [`filters.dom.test.ts`][filters.dom.test.ts] `opens the address that holds what was typed and chosen`, `goes back to the first page when a filter changes`, `keeps the active filters when the options cannot be loaded and another is added`, `tells the browser not to put back the old value of any control on Back`<br>**UI:** [`filters.spec.ts`][filters.spec.ts] `reloading page 2 of filtered results keeps the filters and the page`, `going back keeps the filters in the form and in the next Apply` |
| Invalid year range in the browser | **Unit:** [`query.test.ts`][query.test.ts] `rejects a range in the wrong order, naming both years as the API does`; [`filters.dom.test.ts`][filters.dom.test.ts] `explains years in the wrong order, marks both fields and applies nothing`, `explains a year that is not valid, goes to its field and applies nothing`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `asks to correct an impossible year range instead of asking the API` |

## Accent- and case-insensitive search ([#11](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/11))

| Scenario | Tests |
|---|---|
| Search matches artist and title | **Slice:** [`RecordSearchTest`][RecordSearchTest] `searchMatchesTheTitle`, `searchMatchesTheArtist`, `searchDoesNotLookInTheLabel`, `searchDoesNotLookInTheStyle`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets the records that match a search` |
| Search ignores case and accents | **Slice:** [`RecordSearchTest`][RecordSearchTest] `artistSearchIgnoresCaseAndAccents`, `titleSearchIgnoresCaseAndAccents`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `searchWithAnAccentInTheAddressFindsTheSameRecordsAsWithoutIt` |
| Search ignores extra spaces | **Unit:** [`SearchTermNormaliserTest`][SearchTermNormaliserTest] `trimsAndCollapsesWhitespace`<br>**Slice:** [`RecordSearchTest`][RecordSearchTest] `extraSpacesFindTheSameRecordsAsSingleSpaces` |
| Special characters are matched literally | **Slice:** [`RecordSearchTest`][RecordSearchTest] `slashMatchesLiterally`, `apostropheMatchesLiterallyAndDoesNotBreakTheQuery`, `percentMatchesLiterally`, `underscoreMatchesLiterally`, `fullWidthPercentMatchesLiterally`, `fullWidthUnderscoreMatchesLiterally`, `fullWidthBackslashMatchesLiterally`, `nullCharacterMatchesNothing` |
| Empty or blank search returns the whole catalogue (D9) | **Unit:** [`SearchTermNormaliserTest`][SearchTermNormaliserTest] `absentEmptyOrBlankIsNoSearch`; [`query.test.ts`][query.test.ts] `treats empty values as not filtered: %s`<br>**Slice:** [`RecordSearchTest`][RecordSearchTest] `emptyOrBlankTermIsTheWholeCatalogue`, `blankTermStillAppliesTheFilters`; [`RecordControllerTest`][RecordControllerTest] `emptyFilterValuesMeanNoFilter` |
| Search combined with filters and pagination | **Slice:** [`RecordSearchTest`][RecordSearchTest] `searchCombinesWithFiltersAndPagination`; [`RecordControllerTest`][RecordControllerTest] `searchEveryFilterAndThePaginationReachTheService`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `walkingThePagesOfAFilteredSearchFindsEveryMatchOnce` |
| No results | **Unit:** [`catalogue.test.ts`][catalogue.test.ts] `says that nothing matches instead of that the catalogue is empty`<br>**Slice:** [`RecordSearchTest`][RecordSearchTest] `noMatchIsAnEmptyPageWithZeroTotals` |
| Search in the browser | **Unit:** [`filters.dom.test.ts`][filters.dom.test.ts] `opens the address that holds what was typed and chosen`<br>**UI:** [`search.spec.ts`][search.spec.ts] `searching without accents finds the accented artist` |

## Cart ([#12](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/12))

| Scenario | Tests |
|---|---|
| First add creates the cart | **Unit:** [`CartTest`][CartTest] `addingARecordCreatesALineWithThatQuantity`; [`cart-store.test.ts`][cart-store.test.ts] `creates the cart on the first add and remembers its id`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `adds the record of the card that was clicked`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `createCartAnswers201WithItsLocationAndTheEmptyCart`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `changesToOneCartLeaveAnotherCartWithTheSameRecordAsItWas`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `creates an empty cart`, `adds a record and gets the whole cart`<br>**API:** [`CartApiTest`][CartApiTest] `addingARecordToANewCartGivesItsTotal`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `the cart survives a reload and moving between pages` |
| Adding a record already in the cart increments its quantity | **Unit:** [`CartTest`][CartTest] `addingARecordAlreadyInTheCartIncrementsItsQuantityInsteadOfAddingALine`; [`add-to-cart.dom.test.ts`][add-to-cart.dom.test.ts] `shows the copies in the cart when the answer to an add is lost`<br>**Slice:** [`CartRepositoryTest`][CartRepositoryTest] `addingARecordAgainAfterReloadingUpdatesTheExistingRow`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `addingTheSameRecordInASecondRequestRaisesItsQuantity`<br>**API:** [`CartApiTest`][CartApiTest] `addingTheSameRecordTwiceThenRemovingItEmptiesTheCart`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `adding a record that is already in the cart increases its quantity` |
| Total is the sum of price times quantity | **Unit:** [`CartTest`][CartTest] `totalIsTheSumOfPriceTimesQuantity`, `totalKeepsTwoDecimalsForWholePrices`; [`cart.test.ts`][cart.test.ts] `shows every line and the amounts the API sent`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `getCartReturnsItsItemsAndTotal`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `addChangeQuantityAndRemoveKeepTheCartAndItsTotal`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `gets a cart with its items and total`<br>**API:** [`CartApiTest`][CartApiTest] `searchAddAndChangeQuantityUpdatesTheTotal`<br>**UI:** [`golden-path.spec.ts`][golden-path.spec.ts] `a shopper searches, filters, adds two records and gets the right total` |
| Change the quantity | **Unit:** [`CartTest`][CartTest] `changingTheQuantitySetsItOnThatLineOnly`, `totalFollowsQuantityChangesAndRemovals`; [`cart.dom.test.ts`][cart.dom.test.ts] `sends the new quantity and shows the amounts of the answer`, `shows the new quantity when the shop saved it`, `says that the change failed when it is refused and the cart cannot be read`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `changeQuantityReturnsTheWholeCart`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `addChangeQuantityAndRemoveKeepTheCartAndItsTotal`, `changesToOneCartLeaveAnotherCartWithTheSameRecordAsItWas`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `sets the quantity of a record and gets the whole cart`<br>**API:** [`CartApiTest`][CartApiTest] `searchAddAndChangeQuantityUpdatesTheTotal`<br>**UI:** [`golden-path.spec.ts`][golden-path.spec.ts] `a shopper searches, filters, adds two records and gets the right total`; [`cart.spec.ts`][cart.spec.ts] `a quantity typed just before clicking a link is saved` |
| Quantity must be at least 1 | **Unit:** [`CartTest`][CartTest] `changingTheQuantityBelowOneIsRejectedAndLeavesTheLineUnchanged`; [`cart.dom.test.ts`][cart.dom.test.ts] `explains a quantity that is not valid and does not send it`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `quantityBelowOneIsA400NamingIt`; [`CartRepositoryTest`][CartRepositoryTest] `databaseRejectsQuantityBelowOne`<br>**API:** [`CartApiTest`][CartApiTest] `rejectsAnInvalidItemAndLeavesTheCartEmpty` |
| Remove a line | **Unit:** [`CartTest`][CartTest] `removingARecordRemovesItsLineOnly`, `totalFollowsQuantityChangesAndRemovals`; [`cart.dom.test.ts`][cart.dom.test.ts] `takes the line out, says so and moves the focus to the heading`, `takes the line out when the shop removed the record`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `removeItemReturnsTheWholeCart`; [`CartRepositoryTest`][CartRepositoryTest] `removedLineIsDeletedFromTheDatabase`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `addChangeQuantityAndRemoveKeepTheCartAndItsTotal`, `changesToOneCartLeaveAnotherCartWithTheSameRecordAsItWas`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `takes the last record out and gets the empty cart`<br>**API:** [`CartApiTest`][CartApiTest] `addingTheSameRecordTwiceThenRemovingItEmptiesTheCart` |
| Empty cart | **Unit:** [`CartTest`][CartTest] `newCartIsEmptyWithZeroTotal`; [`cart.test.ts`][cart.test.ts] `shows the same empty message for no cart and for a cart without items`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `createCartAnswers201WithItsLocationAndTheEmptyCart`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `addChangeQuantityAndRemoveKeepTheCartAndItsTotal`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `creates an empty cart`<br>**API:** [`CartApiTest`][CartApiTest] `addingTheSameRecordTwiceThenRemovingItEmptiesTheCart` |
| Unknown or malformed identifiers | **Unit:** [`CartServiceTest`][CartServiceTest] `getUnknownCartIsNotFound`, `addUnknownRecordIsNotFoundAndLeavesTheCartUnchanged`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `unknownCartIsA404OnEveryEndpoint`, `unknownRecordOrItemIsA404`, `cartIdThatIsNotAUuidIsA400`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `gets a 404 with an explanation when the cart does not exist`<br>**API:** [`CartApiTest`][CartApiTest] `answersNotFoundForAnUnknownCart`, `answersNotFoundWhenAddingAnUnknownRecord`, `rejectsACartIdThatIsNotAUuid` |
| Cart survives a reload and navigation | **Unit:** [`cart-store.test.ts`][cart-store.test.ts] `finds the same cart after a reload or on another page`, `shows the cart with $name that is saved late`, `stops waiting for a change that never arrives and shows the cart of the shop`; [`header.dom.test.ts`][header.dom.test.ts] `comes before the content, with the current page marked and the cart counted`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `the cart survives a reload and moving between pages`, `the next page counts a change that was still being saved when the shopper left` |
| A stored cart that no longer exists starts a new cart | **Unit:** [`cart-store.test.ts`][cart-store.test.ts] `adds the record to a new cart, used from then on` |

## Sort the catalogue ([#131](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/131))

| Scenario | Tests |
|---|---|
| Choose an order | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `chosenOrderReachesTheRepositoryWithTheFilterAndThePage`; [`filters.dom.test.ts`][filters.dom.test.ts] `offers the orders of the API and opens the address of the chosen one`, `offers exactly the orders of the API contract`<br>**Slice:** [`RecordSortTest`][RecordSortTest] `eachOrderSortsTheRecords`; [`RecordControllerTest`][RecordControllerTest] `orderReachesTheServiceWithTheSearchTheFiltersAndThePage`<br>**Contract:** [`records.pact.test.ts`][records.pact.test.ts] `gets the catalogue in the order asked for` |
| No order chosen | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `catalogueIsOrderedByIdAscending`, `filteredPageKeepsTheCatalogueOrderAndTheSize`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `withoutParametersAsksForPage0AndTheDefaultSize` |
| Records with the same price or year | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `chosenOrderReachesTheRepositoryWithTheFilterAndThePage`<br>**Slice:** [`RecordSortTest`][RecordSortTest] `recordsWithTheSamePriceAndYearGoByTheOrderTheyWereAdded` |
| Order combined with search, filters and pages | **Unit:** [`CatalogueServiceTest`][CatalogueServiceTest] `chosenOrderReachesTheRepositoryWithTheFilterAndThePage`<br>**Slice:** [`RecordSortTest`][RecordSortTest] `orderCombinesWithTheSearchAFilterAndThePages`, `everyFilterStillAppliesInEveryOrder`; [`RecordControllerTest`][RecordControllerTest] `orderReachesTheServiceWithTheSearchTheFiltersAndThePage`<br>**API:** [`CatalogueApiTest`][CatalogueApiTest] `walkingThePagesOfASortedFilterFindsEveryMatchOnceInOrder` |
| Choosing an order starts at the first page | **Unit:** [`filters.dom.test.ts`][filters.dom.test.ts] `changes the order only when it is applied, from the first page and with the filters` |
| Clear the form | **Unit:** [`filters.dom.test.ts`][filters.dom.test.ts] `goes back to the default order with the search and the filters, or alone` |
| The address keeps the order | **Unit:** [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `asks for the order of the address, shows it and keeps it in the links`; [`catalogue.test.ts`][catalogue.test.ts] `keeps the order in the links to the previous, the next and the last page`; [`query.test.ts`][query.test.ts] `is read from the query string and written back, next to the filters and the page` |
| Going back | **Unit:** [`filters.dom.test.ts`][filters.dom.test.ts] `puts back "$shown" when the page is restored from memory`, `tells the browser not to put back the old value of any control on Back`<br>**UI:** [`filters.spec.ts`][filters.spec.ts] `going back keeps the order in the records and in the control` |
| An empty order | **Slice:** [`RecordControllerTest`][RecordControllerTest] `emptyOrderIsTheDefaultOne` |
| An order that does not exist | **Unit:** [`query.test.ts`][query.test.ts] `is ignored when it is not a known one: "%s"`; [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `ignores an unknown order in the address`<br>**Slice:** [`RecordControllerTest`][RecordControllerTest] `unknownOrderIsA400NamingTheValue` |

## Stock control in the cart ([#132](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/132))

| Scenario | Tests |
|---|---|
| Add up to the stock | **Unit:** [`CartTest`][CartTest] `addingUpToExactlyTheStockIsAccepted`, `addingMoreThanTheStockIsRefusedAndLeavesTheCartUnchanged`, `copiesOfOtherRecordsDoNotCount`; [`CartServiceTest`][CartServiceTest] `addItemRefusesARecordWithStock0` |
| Change the quantity | **Unit:** [`CartTest`][CartTest] `changingToExactlyTheStockIsAccepted`, `changingToMoreThanTheStockIsRefusedAndLeavesTheCartUnchanged` |
| Not enough stock in the API | **Unit:** [`CartTest`][CartTest] `addingMoreThanTheStockIsRefusedAndLeavesTheCartUnchanged`, `incrementBeyondTheLargestQuantityFailsInsteadOfWrappingAround`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `quantityTheServiceRefusesIsA409`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `aChangeRefusedForStockLeavesTheCommittedCartAsItWas`<br>**API:** [`CartApiTest`][CartApiTest] `refusesMoreCopiesThanTheStockAndLeavesTheCartAsItWas` |
| A cart that already holds more than the stock | **Unit:** [`CartTest`][CartTest] `aCartAboveTheStockCanBeLoweredOrKept`, `aCartAboveTheStockCannotBeRaised`, `aCartAboveTheStockCanBeEmptied`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `aCartAboveAStockThatFellIsReadAsItIsAndCanBeLowered` |
| Two requests at the same time | **Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `ofTwoSimultaneousAddsOfTheLastCopyOneIsRefused` |
| Carts do not reserve copies | **Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `theLastCopyCanBeInTwoCarts` |
| Sold out records in the shop | **Unit:** [`catalogue.dom.test.ts`][catalogue.dom.test.ts] `asks for the page and the filters of the address and shows the records`, `adds the record of the card that was clicked`; [`record-detail.dom.test.ts`][record-detail.dom.test.ts] `says that a record is sold out and has no button to add it`; [`record-detail.test.ts`][record-detail.test.ts] `does not take a record with one copy for a sold out one` |
| The page after a refused add | **Unit:** [`add-to-cart.dom.test.ts`][add-to-cart.dom.test.ts] `says why the shop refused an add and counts the copies the cart really has`; [`cart-store.test.ts`][cart-store.test.ts] `still reports why when the cart cannot be read`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `gets a 409 with an explanation when the record to add is sold out` |
| The page after a refused change | **Unit:** [`cart.dom.test.ts`][cart.dom.test.ts] `says why the shop refused a quantity and shows the cart as it really is`, `still says why a quantity was refused when its line is no longer in the cart`; [`cart-store.test.ts`][cart-store.test.ts] `does not wait for a change refused for lack of stock, even while that page reads the cart`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `gets a 409 with an explanation when the quantity is above the stock`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `a quantity above the stock is refused with the reason, and the cart stays as it was` |

## Discount codes ([#133](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/issues/133))

| Scenario | Tests |
|---|---|
| Apply a code | **Unit:** [`DiscountCodeTest`][DiscountCodeTest] `aPercentageIsRoundedHalfEvenToTwoDecimals`, `aFixedAmountIsNeverMoreThanTheSubtotal`; [`CartTest`][CartTest] `theDiscountIsTakenOffTheSubtotal`, `theTotalIsNeverBelowZero`; [`CartServiceTest`][CartServiceTest] `applyDiscountCodeGivesTheCartTheCodeAndReturnsTheCart`; [`cart.dom.test.ts`][cart.dom.test.ts] `is applied, announced and shown with the amounts of the answer`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `applyDiscountCodeReturnsTheWholeCartWithItsAmounts`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `puts the code in the cart and gets the whole cart`<br>**API:** [`CartApiTest`][CartApiTest] `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| The discount follows the cart | **Unit:** [`CartTest`][CartTest] `changingAQuantityDoesNotApplyTheDiscountTwice`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal`<br>**API:** [`CartApiTest`][CartApiTest] `aDiscountCodeFollowsTheCartUntilItIsRemoved`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `a discount code follows a change of quantity and is still there after a reload` |
| Codes are easy to type | **Unit:** [`DiscountCodeTest`][DiscountCodeTest] `capitalLettersAndSurroundingSpacesDoNotMatter`, `capitalLettersDoNotDependOnTheLanguageOfTheServer`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `applyDiscountCodeReturnsTheWholeCartWithItsAmounts`<br>**API:** [`CartApiTest`][CartApiTest] `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| One code for each cart | **Unit:** [`CartTest`][CartTest] `anotherCodeReplacesTheFirstOne`; [`CartServiceTest`][CartServiceTest] `applyAnotherDiscountCodeReplacesTheFirstOne`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal`<br>**API:** [`CartApiTest`][CartApiTest] `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| A code that cannot be used | **Unit:** [`CartServiceTest`][CartServiceTest] `applyAnUnknownDiscountCodeIsNotFoundAndTheCartKeepsItsCode`, `applyAnExpiredDiscountCodeIsRefusedAndTheCartKeepsItsCode`; [`cart.dom.test.ts`][cart.dom.test.ts] `stays in the field with the reason when it is $name`; [`cart-store.test.ts`][cart-store.test.ts] `reports a code that $name and publishes the cart of the server`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `anUnknownDiscountCodeIsA404`, `anExpiredDiscountCodeIsA409`, `anEmptyDiscountCodeIsA400NamingIt`, `aDiscountCodeOfMoreThan50CharactersIsA400`, `aDiscountCodeOf50CharactersThatDoesNotExistIsA404`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `anUnknownDiscountCodeLeavesTheCommittedCartAsItWas`, `anExpiredDiscountCodeLeavesTheCommittedCartAsItWas`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `gets a 404 with an explanation when the code does not exist`, `gets a 409 with an explanation when the code has expired`<br>**API:** [`CartApiTest`][CartApiTest] `refusesAnExpiredDiscountCodeAndKeepsTheOneOfTheCart` |
| The last day is included | **Unit:** [`DiscountCodeTest`][DiscountCodeTest] `theLastDayIsIncludedInMadridTime`; [`CartServiceTest`][CartServiceTest] `applyDiscountCodeGivesTheCartTheCodeAndReturnsTheCart`, `applyAnExpiredDiscountCodeIsRefusedAndTheCartKeepsItsCode` |
| A code that expires inside the cart | **Unit:** [`CartTest`][CartTest] `aCodeThatExpiresInTheCartStaysThereAndTakesNothingOff`; [`cart.test.ts`][cart.test.ts] `still shows a code that has expired, and says so`; [`cart.dom.test.ts`][cart.dom.test.ts] `is shown with a message when it has expired in the cart`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `aCodeThatExpiredInTheCartIsShownAndTakesNothingOff` |
| Remove the code | **Unit:** [`CartTest`][CartTest] `removingTheCodeGivesTheSubtotalBack`; [`CartServiceTest`][CartServiceTest] `removeTheDiscountCodeOfACartWithoutOneIsNotFound`; [`cart.dom.test.ts`][cart.dom.test.ts] `is removed, and the focus goes to the heading`; [`cart-store.test.ts`][cart-store.test.ts] `answers with the cart when the code to remove is already gone`<br>**Slice:** [`CartControllerTest`][CartControllerTest] `removeDiscountCodeReturnsTheWholeCart`, `removingADiscountCodeThatIsNotThereIsA404`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal`<br>**Contract:** [`cart.pact.test.ts`][cart.pact.test.ts] `takes the code out and gets the whole cart without one`<br>**API:** [`CartApiTest`][CartApiTest] `aDiscountCodeFollowsTheCartUntilItIsRemoved` |
| An empty cart | **Unit:** [`CartTest`][CartTest] `removingTheLastRecordKeepsTheCode`<br>**Service:** [`CartServiceIntegrationTest`][CartServiceIntegrationTest] `theDiscountCodeStaysInTheCartAndFollowsItsSubtotal` |
| The cart page | **Unit:** [`cart.dom.test.ts`][cart.dom.test.ts] `is still there when the page is opened again`; [`cart-store.test.ts`][cart-store.test.ts] `is applied, replaced and removed, and the next page has it`<br>**UI:** [`cart.spec.ts`][cart.spec.ts] `a discount code follows a change of quantity and is still there after a reload` |

## Known gap

**Size above the maximum is capped (#8):** no test gets a page cut off at 100 records, because the seed catalogue has only 66. The limit itself is tested: the query asks for 100 records at most, and the answer states size 100. More seed records would change the expected results of many tests and add little proof, so this gap stays.

## Keeping it up to date

Update this document in the pull request that adds or changes an acceptance criterion, or that renames, moves or deletes a test listed here. The pull request template asks for it.

Every pull request checks the references, in the `pipeline-checks` job. To run the check locally: `node .github/scripts/traceability-check.mjs`. It fails when:

- a linked file does not exist;
- a test named here is not in its file;
- a row of a detailed table does not follow the format of the others, because its tests could not be checked;
- the summary table does not match the detailed tables.

It cannot tell whether a test proves its scenario, or whether a scenario or a test is missing here. That stays with the review.

[CartApiTest]: ../api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/CartApiTest.java
[CartControllerTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/controller/CartControllerTest.java
[CartRepositoryTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/repository/CartRepositoryTest.java
[CartServiceIntegrationTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/service/CartServiceIntegrationTest.java
[CartServiceTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/service/CartServiceTest.java
[CartTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/domain/CartTest.java
[CatalogueApiTest]: ../api-tests/src/test/java/io/github/carlosolles/vinylshop/apitests/CatalogueApiTest.java
[CatalogueServiceIntegrationTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceIntegrationTest.java
[CatalogueServiceTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/service/CatalogueServiceTest.java
[DiscountCodeTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/domain/DiscountCodeTest.java
[RecordControllerTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/controller/RecordControllerTest.java
[RecordFilterRulesTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/domain/RecordFilterRulesTest.java
[RecordFilterTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordFilterTest.java
[RecordSearchTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordSearchTest.java
[RecordSortTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/repository/RecordSortTest.java
[SearchTermNormaliserTest]: ../app/src/test/java/io/github/carlosolles/vinylshop/domain/SearchTermNormaliserTest.java
[add-to-cart.dom.test.ts]: ../frontend/src/components/add-to-cart.dom.test.ts
[cart-store.test.ts]: ../frontend/src/state/cart-store.test.ts
[cart.dom.test.ts]: ../frontend/src/pages/cart.dom.test.ts
[cart.pact.test.ts]: ../frontend/src/api/cart.pact.test.ts
[cart.spec.ts]: ../e2e/tests/cart.spec.ts
[cart.test.ts]: ../frontend/src/pages/cart.test.ts
[catalogue.dom.test.ts]: ../frontend/src/pages/catalogue.dom.test.ts
[catalogue.test.ts]: ../frontend/src/pages/catalogue.test.ts
[filters-view.test.ts]: ../frontend/src/components/filters-view.test.ts
[filters.dom.test.ts]: ../frontend/src/components/filters.dom.test.ts
[filters.spec.ts]: ../e2e/tests/filters.spec.ts
[golden-path.spec.ts]: ../e2e/tests/golden-path.spec.ts
[header.dom.test.ts]: ../frontend/src/layout/header.dom.test.ts
[navigation.spec.ts]: ../e2e/tests/navigation.spec.ts
[query.test.ts]: ../frontend/src/state/query.test.ts
[record-detail.dom.test.ts]: ../frontend/src/pages/record-detail.dom.test.ts
[record-detail.test.ts]: ../frontend/src/pages/record-detail.test.ts
[records.pact.test.ts]: ../frontend/src/api/records.pact.test.ts
[search.spec.ts]: ../e2e/tests/search.spec.ts
[try-again.spec.ts]: ../e2e/tests/try-again.spec.ts
