/**
 * Vitest configuration: three separate suites (D11, ADR 0004).
 *
 * - `unit` (part of `npm test`): fast unit tests of the logic, every `*.test.ts`
 *   that is not one of the two kinds below. They run in plain Node, so logic that
 *   starts to need a DOM fails here instead of going unnoticed.
 * - `dom` (part of `npm test`): `*.dom.test.ts`, the code that builds the pages and
 *   reacts to events, in an emulated DOM.
 * - `pact` (`npm run test:pact`): only `*.pact.test.ts` consumer contract tests,
 *   which start a Pact mock server and write the contracts to `pacts/`. They are
 *   kept out of `npm test` so that run never rewrites the committed contracts.
 *
 * All projects reuse the Vite config (`extends: true`) so tests resolve modules
 * exactly as the build does. What the emulated DOM can prove and what stays in
 * Playwright: docs/test-strategy.md, "Frontend tests with an emulated DOM".
 */
import { configDefaults, defineConfig, mergeConfig } from 'vitest/config';
import viteConfig from './vite.config.ts';

const pactTests = 'src/**/*.pact.test.ts';
const domTests = 'src/**/*.dom.test.ts';

export default mergeConfig(
  viteConfig,
  defineConfig({
    test: {
      // Only measured with `npm test -- --coverage`, so a plain `npm test` stays fast.
      // https://vitest.dev/config/coverage
      coverage: {
        provider: 'v8',
        // Every source file. By default Vitest counts only the files a test imports,
        // which would hide exactly the modules that have no test.
        include: ['src/**/*.ts'],
        reporter: ['text', 'html'],
        // From CONSTRAINTS.md: never lowered, and nothing excluded, to pass (rule F4).
        thresholds: { lines: 80 },
      },
      projects: [
        {
          extends: true,
          test: {
            name: 'unit',
            environment: 'node',
            include: ['src/**/*.test.ts'],
            exclude: [...configDefaults.exclude, pactTests, domTests],
          },
        },
        {
          extends: true,
          test: {
            name: 'dom',
            // jsdom rather than happy-dom: it is slower, but Vitest's guide warns that
            // happy-dom lacks some APIs (https://vitest.dev/guide/environment), and a
            // gap in the emulation would look like a bug of the shop, or hide one.
            environment: 'jsdom',
            include: [domTests],
          },
        },
        {
          extends: true,
          test: {
            name: 'pact',
            environment: 'node',
            include: [pactTests],
            // Deletes the old contracts first, or renamed interactions would stay in them.
            globalSetup: ['src/api/pact-global-setup.ts'],
            // All files write the same contract, so they run one after the other.
            fileParallelism: false,
          },
        },
      ],
    },
  }),
);
