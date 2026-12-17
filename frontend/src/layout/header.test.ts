/**
 * Unit tests for the shared header's navigation links.
 *
 * - Pyramid layer: unit (Vitest, `npm test`).
 * - Risk covered: a page's header links to the wrong place, or does not tell
 *   assistive technology which page is the current one (`aria-current`).
 * - Why this layer: choosing the links is pure logic over the current path;
 *   the rendered header is checked in the browser and by Playwright later.
 * - Real / mocked: everything is real; nothing is mocked.
 */
import { describe, expect, it } from 'vitest';
import { navLinks } from './header';

describe('navLinks', () => {
  it('links to the catalogue and the cart, marking the catalogue as current on /', () => {
    expect(navLinks('/')).toEqual([
      { label: 'Catalogue', href: '/', current: true },
      { label: 'Cart', href: '/cart.html', current: false },
    ]);
  });

  it('treats /index.html as the catalogue', () => {
    expect(navLinks('/index.html')[0]?.current).toBe(true);
  });

  it('marks the cart as current on the cart page', () => {
    expect(navLinks('/cart.html').map((link) => link.current)).toEqual([false, true]);
  });

  it('marks no link as current on a record page', () => {
    expect(navLinks('/record.html').some((link) => link.current)).toBe(false);
  });
});
