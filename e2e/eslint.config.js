// ESLint flat config, same base as frontend/eslint.config.js plus the Playwright
// rules (https://github.com/mskelton/eslint-plugin-playwright). They turn some of
// the project's test rules into checks: no fixed waits, no skipped or focused
// tests (CONSTRAINTS.md, F1 and F3), and role or test-id selectors only.
import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import prettier from 'eslint-config-prettier';
import playwright from 'eslint-plugin-playwright';
import globals from 'globals';
import tseslint from 'typescript-eslint';

export default defineConfig(
  { ignores: ['test-results/', 'playwright-report/'] },
  js.configs.recommended,
  // Type-aware: `no-floating-promises` catches a forgotten `await`, the usual
  // cause of a Playwright test that passes without checking anything.
  tseslint.configs.strictTypeChecked,
  {
    languageOptions: {
      globals: globals.node,
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
  },
  {
    // Page objects and fixtures too: that is where a wait or a CSS selector would hide.
    files: ['tests/**/*.ts', 'pages/**/*.ts', 'fixtures/**/*.ts'],
    extends: [playwright.configs['flat/recommended']],
    rules: {
      // Explicit, so a change in the plugin's preset cannot drop or soften them.
      'playwright/no-wait-for-timeout': 'error',
      // By default the rule accepts test.fixme(), which skips a test just the same.
      // https://github.com/mskelton/eslint-plugin-playwright/blob/main/docs/rules/no-skipped-test.md
      'playwright/no-skipped-test': ['error', { disallowFixme: true }],
      'playwright/no-focused-test': 'error',
      // Not in the preset: bans page.locator('css or xpath').
      'playwright/no-raw-locators': 'error',
    },
  },
  {
    // This file is outside tsconfig, so type-aware rules cannot run on it.
    files: ['**/*.js'],
    extends: [tseslint.configs.disableTypeChecked],
  },
  prettier,
);
