/**
 * Entry point of index.html: the catalogue, one page at a time.
 *
 * The page number is in the query string (`/?page=2`) and the pagination
 * controls are plain links, so reload, bookmarks and back/forward keep the page
 * with no client-side routing (D10). All decisions live in `catalogue-view.ts`;
 * this module only builds elements. Text from the API is always set with
 * `textContent`, never `innerHTML` (docs/api-conventions.md, section 7).
 */
import { listRecords } from '../api/records';
import { renderHeader } from '../layout/header';
import { appRoot } from '../shared/page';
import {
  catalogueView,
  errorView,
  pageFromSearch,
  toApiPage,
  type CatalogueView,
  type Pagination,
  type RecordCard,
} from './catalogue-view';

function element<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  text?: string,
  className?: string,
): HTMLElementTagNameMap[K] {
  const node = document.createElement(tag);
  if (text !== undefined) node.textContent = text;
  if (className !== undefined) node.className = className;
  return node;
}

function link(href: string, text: string): HTMLAnchorElement {
  const anchor = element('a', text);
  anchor.href = href;
  return anchor;
}

function recordItem(card: RecordCard): HTMLLIElement {
  const heading = element('h2');
  heading.append(link(card.href, card.title));
  const price = element('p', card.price, 'price');
  // A price has no role or label a test could find it by.
  price.dataset['testid'] = 'record-price';
  const item = element('li', undefined, 'record-card');
  item.append(
    heading,
    element('p', card.artist),
    element('p', card.details, 'details'),
    price,
    element('p', card.availability),
  );
  return item;
}

function paginationNav(pagination: Pagination): HTMLElement {
  const nav = element('nav', undefined, 'pagination');
  nav.setAttribute('aria-label', 'Pagination');
  // A missing link is left out rather than disabled: there is nowhere to go.
  if (pagination.previousHref !== null) {
    const previous = link(pagination.previousHref, 'Previous page');
    previous.rel = 'prev';
    nav.append(previous);
  }
  nav.append(element('span', pagination.label));
  if (pagination.nextHref !== null) {
    const next = link(pagination.nextHref, 'Next page');
    next.rel = 'next';
    nav.append(next);
  }
  return nav;
}

function viewContent(view: CatalogueView): HTMLElement[] {
  switch (view.kind) {
    case 'list': {
      const list = element('ul', undefined, 'record-list');
      list.append(...view.records.map(recordItem));
      return [element('p', view.summary, 'summary'), list, paginationNav(view.pagination)];
    }
    case 'empty':
      return [element('p', view.message)];
    case 'out-of-range': {
      const message = element('p', `${view.message} `);
      message.append(link(view.lastPageHref, 'Go to the last page'));
      return [message];
    }
    case 'error': {
      const message = element('p', view.message, 'error');
      message.setAttribute('role', 'alert');
      const retry = element('button', 'Try again');
      retry.type = 'button';
      retry.addEventListener('click', () => {
        void load();
      });
      return [message, retry];
    }
  }
}

const heading = element('h1', 'Catalogue');
heading.id = 'catalogue-heading';
const region = element('section');
region.setAttribute('aria-labelledby', heading.id);

async function load(): Promise<void> {
  const displayPage = pageFromSearch(location.search);
  const loading = element('p', 'Loading records…');
  loading.setAttribute('role', 'status');
  region.setAttribute('aria-busy', 'true');
  region.replaceChildren(loading);
  let view: CatalogueView;
  try {
    view = catalogueView(await listRecords({ page: toApiPage(displayPage) }), displayPage);
  } catch (error: unknown) {
    view = errorView(error);
  }
  region.replaceChildren(...viewContent(view));
  region.removeAttribute('aria-busy');
}

renderHeader();
appRoot().replaceChildren(heading, region);
void load();
