/**
 * Playwright configuration of the UI end-to-end tests
 * (https://playwright.dev/docs/test-configuration).
 *
 * The tests run against an app that is already up (`docker compose up --build -d
 * --wait`). There is no `webServer` here on purpose: the same tests can then point
 * at the local stack, the CI stack or any other base URL, as the API tests do.
 */
import { defineConfig, devices } from '@playwright/test';

// GitHub Actions sets CI=true.
const isCI = Boolean(process.env['CI']);

export default defineConfig({
  // Only this folder is searched for tests, so a file in pages/ or fixtures/ is never
  // collected as one.
  testDir: './tests',

  // Tests of the same file run in parallel too, not only the files. Every test
  // has its own browser context and its own cart, so none can disturb another.
  // The number of workers is Playwright's default (half the CPU cores).
  fullyParallel: true,

  // A forgotten `test.only` would silently leave the rest of the suite out.
  forbidOnly: isCI,

  // Retries detect flaky tests, they do not hide them: a test that fails and then
  // passes is reported as "flaky" and gets an issue (CONSTRAINTS.md, "Flaky
  // tests"). One retry is enough to tell. None locally, so whoever writes a flaky
  // test sees it fail.
  retries: isCI ? 1 : 0,

  // `list` prints each test as it ends; `html` writes playwright-report/, with
  // the trace and video of every failure. `open: 'never'`: by default a failed
  // local run starts a report server and blocks the terminal. Open it with
  // `npx playwright show-report`.
  reporter: [['list'], ['html', { open: 'never' }]],

  use: {
    // Which shop to test. Page objects only use paths ('/cart.html'). `||`, not
    // `??`: CI passes an unset variable on as an empty string.
    baseURL: process.env['E2E_BASE_URL'] || 'http://localhost:8080',

    // Recorded for every run, kept only for failures: a passing run leaves nothing
    // behind, and a failure that does not happen again (a flaky test) still has
    // its evidence, which 'on-first-retry' would miss.
    trace: 'retain-on-failure',
    video: 'retain-on-failure',
  },

  projects: [
    {
      // One browser: the suite covers the shop's wiring, not browser differences,
      // and each extra browser would repeat the whole run (ADR 0002, fast PR suite).
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
