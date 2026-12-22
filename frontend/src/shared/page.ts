/**
 * Shared page shell, imported by every page entry (D10: one HTML file per
 * screen, shared code as TypeScript modules). The site header lives in
 * `src/layout/header.ts`.
 */

/** Returns the page's `#app` element, failing loudly if the HTML lacks it. */
export function appRoot(): HTMLElement {
  const root = document.getElementById('app');
  if (root === null) {
    throw new Error('Missing #app element');
  }
  return root;
}
