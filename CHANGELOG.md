# Changelog

What each version of the Vinyl Shop brings, newest first. The Vinyl Shop is a small online record shop, built to show a complete QA automation setup around it: tests at every layer, pipelines and reports.

Each version of the shop in the [project plan](vinyl-shop-qa-showcase-plan.md) (v1, v2...) is a major version here. The [releases on GitHub](https://github.com/CarlosOlles/vinyl-shop-qa-showcase/releases) have their dates and their code.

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
