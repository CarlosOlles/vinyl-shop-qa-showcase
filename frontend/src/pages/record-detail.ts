/**
 * Entry point of record.html: one record, named by the query string
 * (`record.html?id=42`), so deep links and reload work with no client-side
 * routing (D10). All decisions live in `record-detail-view.ts`; this module only
 * builds elements. Text from the API is always set with `textContent`, never
 * `innerHTML` (docs/api-conventions.md, section 7).
 */
import { addToCart } from '../components/add-to-cart';
import { renderHeader } from '../layout/header';
import { element, focusHeading, link } from '../shared/dom';
import { appRoot } from '../shared/page';
import { loadRecordView, type RecordView } from './record-detail-view';

function viewContent(view: RecordView): HTMLElement[] {
  switch (view.kind) {
    case 'record': {
      const fields = element('dl');
      for (const { term, value } of view.fields) {
        fields.append(element('dt', term), element('dd', value));
      }
      const price = element('p', view.price, 'price');
      // A price has no role or label a test could find it by.
      price.dataset['testid'] = 'record-price';
      return [
        element('h1', view.title),
        element('p', view.artist, 'artist'),
        price,
        fields,
        ...(view.soldOut ? [] : addToCart(view.id, view.title)),
      ];
    }
    case 'not-found':
      return [
        element('h1', 'Record not found'),
        element('p', view.message),
        link('/', 'Back to the catalogue'),
      ];
    case 'error': {
      const message = element('p', view.message, 'error');
      message.setAttribute('role', 'alert');
      const retry = element('button', 'Try again');
      retry.type = 'button';
      retry.addEventListener('click', () => {
        void load().then(() => {
          // This page's heading is part of what is loaded.
          const heading = region.querySelector('h1');
          if (heading !== null) focusHeading(heading);
        });
      });
      return [element('h1', 'Record'), message, retry];
    }
  }
}

const region = element('div', undefined, 'record-detail');

async function load(): Promise<void> {
  const loading = element('p', 'Loading record…');
  loading.setAttribute('role', 'status');
  region.setAttribute('aria-busy', 'true');
  region.replaceChildren(loading);
  const view = await loadRecordView(location.search);
  document.title = view.documentTitle;
  region.replaceChildren(...viewContent(view));
  region.removeAttribute('aria-busy');
}

renderHeader();
appRoot().replaceChildren(region);
void load();
