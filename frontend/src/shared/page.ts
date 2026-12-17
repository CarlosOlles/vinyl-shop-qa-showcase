/**
 * Shared page shell, imported by every page entry (D10: one HTML file per
 * screen, shared code as TypeScript modules). The site header lives in
 * `src/layout/header.ts`.
 */

/** Renders a placeholder for a screen that is not built yet. */
export function renderPlaceholder(root: HTMLElement, heading: string): void {
  const title = document.createElement('h1');
  title.textContent = heading;
  const note = document.createElement('p');
  note.textContent = 'Coming soon.';
  root.replaceChildren(title, note);
}

/** Returns the page's `#app` element, failing loudly if the HTML lacks it. */
export function appRoot(): HTMLElement {
  const root = document.getElementById('app');
  if (root === null) {
    throw new Error('Missing #app element');
  }
  return root;
}
