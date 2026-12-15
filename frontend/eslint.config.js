// ESLint flat config (https://eslint.org/docs/latest/use/configure/).
// Type-aware rules from typescript-eslint catch unsafe `any` and floating
// promises, which matter in a framework-free frontend full of fetch calls.
// eslint-config-prettier goes last: Prettier owns formatting, ESLint owns bugs.
import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import prettier from 'eslint-config-prettier';
import globals from 'globals';
import tseslint from 'typescript-eslint';

export default defineConfig(
  { ignores: ['dist/', 'coverage/', 'pacts/'] },
  js.configs.recommended,
  tseslint.configs.strictTypeChecked,
  {
    languageOptions: {
      globals: globals.browser,
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
  },
  {
    // Config files run in Node, not in the browser.
    files: ['*.config.{js,ts}'],
    languageOptions: { globals: globals.node },
  },
  {
    // Plain JS files (this config) are outside tsconfig, so type-aware rules cannot run on them.
    files: ['**/*.js'],
    extends: [tseslint.configs.disableTypeChecked],
  },
  prettier,
);
