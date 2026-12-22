/**
 * Opens a page of the shop in the emulated DOM and finds things in it the way a
 * shopper does: by label and by visible text, not by class or structure.
 */
import { expect, vi, type MockInstance } from 'vitest';
import { CART_ID_KEY } from '../src/state/cart-store';
import { CART_ID, type FakeApi } from './fake-api';

let addListener: MockInstance<typeof window.addEventListener> | undefined;

/**
 * Opens `path` as a page load would: an empty document and freshly loaded modules.
 *
 * @param load imports the page's entry module, which builds the page when it runs
 */
export async function openPage(
  path: string,
  api: FakeApi,
  load: () => Promise<unknown>,
): Promise<void> {
  vi.stubGlobal('fetch', api.fetch);
  // Recorded so `closePage` can remove them: the window outlives the page here.
  addListener = vi.spyOn(window, 'addEventListener');
  // jsdom does not navigate; this only sets the address the page will read.
  history.replaceState(null, '', path);
  document.body.innerHTML = '<main id="app"></main>';
  // The page modules keep their state (elements, cart) for as long as they are loaded.
  vi.resetModules();
  await load();
}

/** Undoes `openPage`, and fails the test if the page sent a request it did not expect. */
export function closePage(api: FakeApi): void {
  for (const [type, listener] of addListener?.mock.calls ?? []) {
    window.removeEventListener(type, listener);
  }
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
  localStorage.clear();
  document.body.replaceChildren();
  expect(api.unexpected).toEqual([]);
}

/** The browser remembers the cart from an earlier visit. */
export function rememberCart(): void {
  localStorage.setItem(CART_ID_KEY, CART_ID);
}

/** The button or link whose accessible name is `name`. */
export function control(name: string): HTMLElement {
  const found = [...document.querySelectorAll<HTMLElement>('button, a')].filter(
    (candidate) => (candidate.getAttribute('aria-label') ?? candidate.textContent) === name,
  );
  return only(found, name);
}

/** The form field labelled `label`. */
export function field(label: string): HTMLInputElement | HTMLSelectElement {
  const found = [
    ...document.querySelectorAll<HTMLInputElement | HTMLSelectElement>('input, select'),
  ].filter((candidate) => candidate.labels?.[0]?.textContent === label);
  return only(found, label);
}

/** The text of the page's main content. */
export function mainText(): string {
  return document.querySelector('main')?.textContent ?? '';
}

/** The texts now in the elements that screen readers announce with this role. */
export function announced(role: 'status' | 'alert'): string[] {
  return [...document.querySelectorAll(`[role="${role}"]`)]
    .map((node) => node.textContent)
    .filter((text) => text !== '');
}

/** The texts shown in the style of an error, which is all jsdom can tell of their look. */
export function shownAsErrors(): string[] {
  return [...document.querySelectorAll('.error')]
    .map((node) => node.textContent)
    .filter((text) => text !== '');
}

/** Whether part of the page is marked as loading; screen readers may skip it meanwhile. */
export function isBusy(): boolean {
  return document.querySelector('[aria-busy="true"]') !== null;
}

/** Types a value and leaves the field, which is when the browser reports the change. */
export function enter(label: string, value: string): void {
  const input = field(label);
  input.value = value;
  input.dispatchEvent(new Event('change', { bubbles: true }));
}

/**
 * Clicks a control.
 *
 * @param detail the click count the browser reports: 2 for the second click of a
 *     double click, 0 for the keyboard
 */
export function click(name: string, detail = 1): void {
  control(name).dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, detail }));
}

/** What the browser sends when Back shows a page again; `persisted`: from its memory. */
export function showAgain(persisted: boolean): void {
  window.dispatchEvent(new PageTransitionEvent('pageshow', { persisted }));
}

function only<T>(found: T[], name: string): T {
  const [first] = found;
  if (first === undefined || found.length > 1) {
    throw new Error(`Expected one "${name}" but found ${String(found.length)}`);
  }
  return first;
}
