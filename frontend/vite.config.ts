/**
 * Vite build and dev-server configuration.
 *
 * - Multi-page app (D10, ADR 0005 `docs/adr/0005-multi-page-frontend.md`): every
 *   screen is a real HTML file, so each one is listed as a build input. Adding a
 *   page means adding it here, or Vite silently leaves it out of `dist/`.
 * - The dev server proxies `/api` to the Spring Boot app on port 8080, so the
 *   browser sees one origin, exactly as in the packaged app, where Spring Boot serves
 *   both the static files and the API (D1, ADR 0003). No CORS configuration is
 *   needed anywhere.
 */
import { resolve } from 'node:path';
import { defineConfig } from 'vite';

const root = import.meta.dirname;

export default defineConfig({
  build: {
    rolldownOptions: {
      input: {
        catalogue: resolve(root, 'index.html'),
        record: resolve(root, 'record.html'),
        cart: resolve(root, 'cart.html'),
      },
    },
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
