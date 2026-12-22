# UI end-to-end tests

Playwright + TypeScript tests of the shop in a real browser. They cover only what needs one: the golden path and the wiring between pages ([test strategy](../docs/test-strategy.md)).

## Run

Needs Node 24 (the exact version is in [`frontend/.nvmrc`](../frontend/.nvmrc), the only place it is pinned) and a running app: `docker compose up --build -d --wait` in the root folder.

```sh
cd e2e
npm ci
npx playwright install chromium      # once, and after each Playwright update

npx playwright test                  # everything
npx playwright test --grep "@smoke"  # only the golden path (every PR)
npx playwright test --grep "@regression"
npx playwright test --ui             # pick tests and step through them
npx playwright show-report           # last report; failures include trace and video
npm run typecheck && npm run lint
```

`E2E_BASE_URL` says which shop to test; the default is `http://localhost:8080`.

## Conventions

- **Import `test` and `expect` from `fixtures/index.ts`**, never from `@playwright/test`. It provides `cataloguePage`, `recordPage`, `cartPage`, `seedCart` and `goBackWithReload`.
- **Page objects (`pages/`) hold selectors and actions, never assertions.** Selectors are roles, or test ids where an element has no role or label (amounts). ESLint rejects CSS and XPath selectors.
- **Prepare state through the API.** `await seedCart([{ title: 'Kid A', quantity: 1 }])` creates a cart and stores its id in the browser. Call it before opening a page.
- **Test data is the catalogue seed** ([`V3__seed_catalogue.sql`](../app/src/main/resources/db/migration/V3__seed_catalogue.sql)). Tests never change it, and each has its own browser and cart, so all run in parallel.
- **Test Back with `goBackWithReload()`.** It fails if the browser restored the page from memory instead of loading it again, where these bugs cannot appear.
- **Mock only a failure** the running shop cannot produce on demand, with `page.route`. It also switches the browser's cache off, so never use it in a test about cached answers.
- **Every test has a tag**: `@smoke` (every PR) or `@regression` (nightly).
- **No fixed waits.** Use assertions that wait (`await expect(locator)...`). After `search` or `filterBy`, assert something the previous results did not show.
- **Every file starts with a header**: layer, risk covered, why this layer, what is real and what is mocked.
