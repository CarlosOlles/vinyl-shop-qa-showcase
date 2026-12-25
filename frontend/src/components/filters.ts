/**
 * The catalogue's search box, filters and order. Applying them opens the address that
 * holds them (`state/query.ts`), so the results are a normal page load: reload,
 * sharing and back/forward need no extra code (D10). Nothing is applied while
 * typing or choosing, only on submit, so no control changes the page by surprise
 * (WCAG 3.2.2).
 *
 * The form is usable at once; the options and year limits are filled in when
 * the facets arrive.
 */
import { filterParams, getFacets, type Facets, type RecordFilters } from '../api/records';
import { element, link } from '../shared/dom';
import { catalogueHref, filtersFromSearch, yearRangeError } from '../state/query';
import { optionValues, SORT_LABELS, yearLimitsHint } from './filters-view';

const HINT_ID = 'year-hint';
const ERROR_ID = 'year-error';

function field(labelText: string, control: HTMLInputElement | HTMLSelectElement): HTMLElement {
  control.id = `filter-${control.name}`;
  const label = element('label', labelText);
  label.htmlFor = control.id;
  const wrapper = element('div', undefined, 'field');
  wrapper.append(label, control);
  return wrapper;
}

/**
 * A select for one filter, or for the order. `fillSelect` or `sortSelect` give it its
 * options.
 *
 * `autocomplete="off"` here and in `textInput` is about history, not suggestions:
 * when Back reloads the page, the browser would put back the value chosen just
 * before leaving. That choice is not an option until the facets arrive, so the
 * select would end up on "Any" while its filter still applies, and the next Apply
 * would drop the filter. The order would be a wrong one: the one chosen last, next to
 * results in another order.
 */
function filterSelect(name: 'label' | 'style' | 'format' | 'sort'): HTMLSelectElement {
  const select = element('select');
  select.name = name;
  select.autocomplete = 'off';
  return select;
}

/**
 * The initial value goes in `defaultValue`, so `form.reset()` returns to the
 * filters of the address (see `pageshow` below).
 */
function textInput(name: keyof RecordFilters, value: string): HTMLInputElement {
  const input = element('input');
  input.name = name;
  input.defaultValue = value;
  input.autocomplete = 'off';
  return input;
}

function yearInput(name: 'yearFrom' | 'yearTo', year: number | undefined): HTMLInputElement {
  // Not type="number": its value is empty for text that is not a number, so the
  // mistake could not be reported, and scrolling over it changes the year.
  const input = textInput(name, year === undefined ? '' : String(year));
  input.inputMode = 'numeric';
  input.setAttribute('aria-describedby', `${HINT_ID} ${ERROR_ID}`);
  return input;
}

function fillSelect(
  select: HTMLSelectElement,
  available: readonly string[],
  active: string | undefined,
): void {
  // Kept across the refill: the shopper may have chosen before the facets arrived.
  const chosen = select.options.length === 0 ? (active ?? '') : select.value;
  select.replaceChildren(
    new Option('Any', ''),
    ...optionValues(available, active).map((value) => new Option(value, value, value === active)),
  );
  select.value = chosen;
}

/** The order. Unlike the filters, its options do not depend on the catalogue. */
function sortSelect(active: RecordFilters['sort']): HTMLSelectElement {
  const select = filterSelect('sort');
  select.append(new Option('Default order', ''));
  for (const [value, label] of Object.entries(SORT_LABELS)) {
    // Selected by default too, so `form.reset()` returns to it (see `pageshow` below).
    select.append(new Option(label, value, value === active, value === active));
  }
  return select;
}

/** Builds the form showing `filters`, the ones the page was opened with. */
export function filterForm(filters: RecordFilters): HTMLFormElement {
  const form = element('form', undefined, 'filters');
  form.setAttribute('role', 'search');
  form.setAttribute('aria-label', 'Catalogue');

  const search = textInput('q', filters.q ?? '');
  search.type = 'search';
  const yearFrom = yearInput('yearFrom', filters.yearFrom);
  const yearTo = yearInput('yearTo', filters.yearTo);
  const selects = {
    label: filterSelect('label'),
    style: filterSelect('style'),
    format: filterSelect('format'),
  };
  const fillSelects = (facets: Pick<Facets, 'labels' | 'styles' | 'formats'>): void => {
    fillSelect(selects.label, facets.labels, filters.label);
    fillSelect(selects.style, facets.styles, filters.style);
    fillSelect(selects.format, facets.formats, filters.format);
  };
  const sort = sortSelect(filters.sort);
  fillSelects({ labels: [], styles: [], formats: [] });

  const yearHint = element('p', undefined, 'hint');
  yearHint.id = HINT_ID;
  const yearError = element('p', undefined, 'error');
  yearError.id = ERROR_ID;
  yearError.setAttribute('role', 'alert');
  const facetsStatus = element('p', undefined, 'hint');
  facetsStatus.setAttribute('role', 'status');

  /** Shows or clears the year message; returns the first field to correct. */
  const validateYears = (): HTMLInputElement | undefined => {
    const error = yearRangeError(yearFrom.value, yearTo.value);
    yearError.textContent = error?.message ?? '';
    const invalid = [yearFrom, yearTo].filter((input) =>
      error?.fields.some((name) => name === input.name),
    );
    for (const input of [yearFrom, yearTo]) {
      input.setAttribute('aria-invalid', String(invalid.includes(input)));
    }
    return invalid[0];
  };

  // Always in the page, even empty, so screen readers announce their text.
  const messages = element('div', undefined, 'messages');
  messages.append(yearHint, yearError, facetsStatus);
  const submit = element('button', 'Apply');
  submit.type = 'submit';
  const actions = element('div', undefined, 'actions');
  actions.append(submit);
  // Also when there is only an order: it is part of what the form can change.
  if (filterParams(filters).size > 0) {
    actions.append(link(catalogueHref({}), 'Clear search and filters'));
  }

  form.append(
    field('Search artist or title', search),
    field('Year from', yearFrom),
    field('Year to', yearTo),
    field('Label', selects.label),
    field('Style', selects.style),
    field('Format', selects.format),
    field('Sort by', sort),
    messages,
    actions,
  );

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const invalid = validateYears();
    if (invalid !== undefined) {
      invalid.focus();
      return;
    }
    // Read back through the query-string mapping, so what is typed and what is
    // in an address follow the same rules. No page: new results start at the first.
    const typed = new URLSearchParams();
    for (const control of [search, yearFrom, yearTo, ...Object.values(selects), sort]) {
      typed.set(control.name, control.value);
    }
    location.assign(catalogueHref(filtersFromSearch(typed.toString())));
  });

  // Going back can restore this page from memory with the values typed just before
  // leaving it; put back the ones its results were made with.
  window.addEventListener('pageshow', (event) => {
    if (event.persisted) {
      form.reset();
      validateYears();
    }
  });

  const loadFacets = async (): Promise<void> => {
    try {
      const facets = await getFacets();
      fillSelects(facets);
      yearHint.textContent = yearLimitsHint(facets);
    } catch {
      // The search and the years work without the facets, so the form stays usable.
      facetsStatus.textContent =
        'The label, style and format options could not be loaded. Reload the page to try again.';
    }
  };
  validateYears();
  void loadFacets();
  return form;
}
