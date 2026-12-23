/**
 * Configuration of the Allure report (https://allurereport.org/docs/v3/configure/).
 * build-report.mjs runs Allure with it; the paths are relative to the repository root.
 */
import { defineConfig } from 'allure';

export default defineConfig({
  name: 'Vinyl Shop: full regression',
  output: 'build/test-report/allure',

  // One line per run. Allure reads the file, adds this run and draws the trends from it.
  // The nightly brings it from the run before (nightly.yml, job test-report).
  historyPath: 'build/allure-history/history.jsonl',
  // A month of nightlies. Every line holds all the tests, so without a limit the file
  // would grow by about 0.7 MB each night.
  historyLimit: 30,

  // The commit is what the triage needs first. Not the environment: the page is public.
  variables: process.env.GITHUB_SHA ? { Commit: process.env.GITHUB_SHA.slice(0, 7) } : {},

  // A first guess for the triage, which has the last word (docs/triage-guide.md). A test
  // goes to the first category that matches, so the order matters.
  categories: {
    rules: [
      {
        // The test never reached the shop: Docker, the network or the browser failed.
        name: 'Infrastructure problems',
        id: 'infrastructure',
        matchers: [
          {
            statuses: ['failed', 'broken'],
            message:
              /ECONNREFUSED|ERR_CONNECTION_REFUSED|valid Docker environment|Container startup failed|Executable doesn't exist/,
          },
          // Java's HTTP client gives this exception no message.
          { statuses: ['failed', 'broken'], trace: /java\.net\.ConnectException/ },
        ],
      },
      {
        // "broken": the test stopped with an error that is not an assertion, or ran out of
        // time. Playwright calls every thrown error "failed", hence the second line.
        name: 'Test failures',
        id: 'test',
        matchers: [
          { statuses: ['broken'] },
          { statuses: ['failed'], message: /^(TypeError|ReferenceError)\b/ },
        ],
      },
      {
        // "failed": an assertion did not hold, so the shop answered something else.
        name: 'Product failures',
        id: 'product',
        matchers: { statuses: ['failed'] },
      },
    ],
  },

  plugins: {
    awesome: {
      options: {
        // The layer comes from build-report.mjs. Java names the class in `suite`, the other
        // two tools name the file in `parentSuite` or `suite`.
        groupBy: ['layer', 'parentSuite', 'suite', 'subSuite'],
      },
    },
  },
});
