/**
 * Shared layout: the site header every page imports (D10: one HTML file per
 * screen, shared code as TypeScript modules). It also loads the shared styles,
 * so a page that renders the header gets the shop's look. The cart count joins
 * the header in Task 27.
 */
import '../styles.css';

export interface NavLink {
  label: string;
  href: string;
  /** True for the page being shown; rendered as `aria-current="page"`. */
  current: boolean;
}

/** The header's links, with the one for `pathname` marked as current. */
export function navLinks(pathname: string): NavLink[] {
  const isCatalogue = pathname === '/' || pathname === '/index.html';
  return [
    { label: 'Catalogue', href: '/', current: isCatalogue },
    { label: 'Cart', href: '/cart.html', current: pathname === '/cart.html' },
  ];
}

/**
 * Puts the header (shop name and main navigation) at the start of `<body>`,
 * before the page's `<main>`.
 */
export function renderHeader(pathname: string = location.pathname): void {
  const brand = document.createElement('a');
  brand.className = 'brand';
  brand.href = '/';
  brand.textContent = 'Vinyl Shop';

  const list = document.createElement('ul');
  for (const link of navLinks(pathname)) {
    const anchor = document.createElement('a');
    anchor.href = link.href;
    anchor.textContent = link.label;
    if (link.current) {
      anchor.setAttribute('aria-current', 'page');
    }
    const item = document.createElement('li');
    item.append(anchor);
    list.append(item);
  }

  const nav = document.createElement('nav');
  nav.setAttribute('aria-label', 'Main');
  nav.append(list);

  const header = document.createElement('header');
  header.className = 'site-header';
  header.append(brand, nav);

  document.body.prepend(header);
}
