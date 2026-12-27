# Changelog

What each version of the Vinyl Shop brings, newest first. The Vinyl Shop is a small online record shop, built to show a complete QA automation setup around it: tests at every layer, pipelines and reports.

Each version of the shop in the [project plan](vinyl-shop-qa-showcase-plan.md) (v1, v2...) is a major version here. The [releases on GitHub](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases) have their dates and their code. A version that is not there yet is finished in `main`, but not released.

## 2.0.0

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

- **The new scenarios have tests too:** the [traceability matrix](docs/traceability.md) now links 74 scenarios to their tests, 29 of them new.
- **Simulated bugs:** the change that brings each bug looks like normal work, and the tests have to find it. The [rules](docs/simulated-bugs.md) say how that is done without hiding it.

All five simulated bugs were caught, and all five are fixed:

| Simulated bug | Caught by | Where |
|---|---|---|
| A search with an accent, such as "Camarón", found nothing | Integration tests with PostgreSQL | Pull request [#148](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/148) |
| The cart showed the discount twice after a change of its records | Unit test | Pull request [#147](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/147) |
| "Price: low to high" showed an error, because the API had renamed that order | Contract test | Pull request [#149](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/149) |
| Choosing an order made the catalogue forget the format filter | API and browser tests | Nightly, after the merge of [#151](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/151). Fixed in [#153](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/153) |
| After going back, "Sort by" could show another order than the one of the records | Browser test | Nightly, after the merge of [#155](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/155). Fixed in [#157](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/157) |

The first three never reached `main`. The other two did, one at a time, until their fix. The [bug log](docs/bug-log.md) has the test that caught each one and how long it took, and the README tells [the story of one of them](README.md#a-bug-from-the-merge-to-the-fix).

### What it does not do

- A cart does not reserve copies, and the stock never goes down, because there are no orders yet.
- The shop has no page to create discount codes: they come with the test data.
- There are no user accounts, orders or payments. Accounts and orders are planned for v3.
- The shop is not hosted anywhere: it runs on your own computer.

## 1.0.0

The first complete version: a simple shop, and all the testing around it. To run it, you only need Docker ([how](README.md#running-it-locally)).

### The shop

- **Catalogue:** see all the records page by page, and open each one to see its artist, title, year, label, style, format, price and stock.
- **Search:** find records by artist or title. Capital letters and accents make no difference: `camaron` finds Camarón.
- **Filters:** by years, label, style and format, alone or together, and also with the search. The address of the page keeps them, so a reload or a shared link shows the same list.
- **Cart:** add records, change how many copies, remove them and see the total. The cart is still there after a reload.
- **REST API:** the website uses it for everything. It is described in [OpenAPI](docs/openapi.yaml), and every error has the same format.

### The testing

- **Tests at every layer:** unit, integration with a real PostgreSQL, contract, API and browser. The [test strategy](docs/test-strategy.md) says what is tested where, and why.
- **Every acceptance scenario has a test:** the [traceability matrix](docs/traceability.md) links the 45 scenarios of v1 to the tests that prove them.
- **Tests of the tests:** coverage shows the code that no test runs, and mutation testing changes the business rules on purpose to check that a test fails.
- **A check on every pull request:** nothing reaches `main` unless the build, the fast tests and the scan for vulnerable dependencies pass.
- **The full regression every night:** it publishes a [report](https://carlosolles.github.io/vinyl-shop-qa-showcase/) with the history of each test, and sends the result to Slack.
- **Six AI skills for QA work:** they propose test cases, explore the shop, write, review and repair tests, and find out why a run failed. A person decides. [AI in QA](docs/ai-in-qa.md) also says what they get wrong.

### What it does not do

- The cart does not check the stock: it accepts more copies than there are, and sold-out records too.
- The catalogue cannot be sorted, and there are no discount codes. Both are planned for v2, with the stock check.
- There are no user accounts, orders or payments.
- The shop is not hosted anywhere: it runs on your own computer.
