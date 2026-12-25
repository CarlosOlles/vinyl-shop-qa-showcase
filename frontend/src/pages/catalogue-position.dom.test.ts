/**
 * Tests of when the catalogue moves to the place in the list where the shopper was.
 *
 * - Pyramid layer: unit, with an emulated DOM (Vitest and jsdom, `npm test`).
 * - Risk covered: the shopper comes back to the top of a long list; a page opened for the
 *   first time starts halfway down; the place is lost when the records fail to load at
 *   first; the page moves under a shopper who is already using it, or fails completely
 *   because the browser blocks its storage.
 * - Why this layer: these are decisions, and the moment of each answer can be chosen here.
 *   That the record is really in view again needs a layout and a history, which only a
 *   browser has (e2e/tests/navigation.spec.ts).
 * - Real / mocked: the page and everything below it are real except `fetch`, a fake
 *   (test-support/fake-api.ts), and the scroll position, a number, because jsdom cannot
 *   scroll. `leave` and `comeBack` do what a browser does with the history entry.
 */
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { FakeApi, held, kindOfBlue, offline, ok } from '../../test-support/fake-api';
import { click, closePage, control, field, openPage, showAgain } from '../../test-support/page';

const RECORDS = 'GET /api/records?page=0';
const records = ok({ content: [kindOfBlue], page: 0, size: 20, totalElements: 1, totalPages: 1 });

let api: FakeApi;

beforeEach(() => {
  api = new FakeApi();
  api.on(
    'GET /api/records/facets',
    ok({ labels: [], styles: [], formats: [], minYear: null, maxYear: null }),
  );
  vi.stubGlobal('scrollTo', (_x: number, y: number) => {
    scrollPageTo(y);
  });
});

afterEach(() => {
  closePage(api);
  sessionStorage.clear();
});

function scrollPageTo(y: number): void {
  vi.stubGlobal('scrollY', y);
}

/** A page load at the top; `state` is what the history entry holds, `null` for a new one. */
async function open(state: unknown = null): Promise<void> {
  scrollPageTo(0);
  await openPage('/', api, () => {
    history.replaceState(state, '');
    return import('./catalogue');
  });
}

async function recordsShown(): Promise<void> {
  await vi.waitFor(() => {
    expect(control('Kind of Blue')).toBeDefined();
  });
}

/** Leaves the page from this place in the list; returns what its history entry holds. */
function leave(y: number): unknown {
  scrollPageTo(y);
  window.dispatchEvent(new PageTransitionEvent('pagehide', { persisted: false }));
  // The next page load must not find this page still listening.
  for (const [type, listener] of vi.spyOn(window, 'addEventListener').mock.calls) {
    window.removeEventListener(type, listener);
  }
  return history.state;
}

async function visitAndLeave(y: number): Promise<unknown> {
  await open();
  await recordsShown();
  return leave(y);
}

it('returns to the same place once the records are there', async () => {
  const answer = held(records);
  api.on(RECORDS, records, answer.answer);
  const entry = await visitAndLeave(4666);

  await open(entry);
  // Too early: the list, and with it that place, does not exist yet.
  expect(scrollY).toBe(0);
  answer.release();

  await recordsShown();
  expect(scrollY).toBe(4666);
});

// Edge case: the same address, but reached by a link. The place belongs to the visit.
it('starts at the top when the same address is opened again', async () => {
  api.on(RECORDS, records);
  await visitAndLeave(4666);

  await open();

  await recordsShown();
  expect(scrollY).toBe(0);
});

// Edge case: the shopper scrolls down to the button, which is not a wish to stay there, and
// reloads once in between, which must not replace the place with the one of the error.
it('returns to the same place after a failure and "Try again"', async () => {
  api.on(RECORDS, records, offline, offline, records);
  let entry = await visitAndLeave(4666);
  await open(entry);
  await vi.waitFor(() => {
    expect(control('Try again')).toBeDefined();
  });
  entry = leave(50);
  await open(entry);
  await vi.waitFor(() => {
    expect(control('Try again')).toBeDefined();
  });
  scrollPageTo(50);

  click('Try again');

  await recordsShown();
  expect(scrollY).toBe(4666);
});

it('does not move after "Try again" on a first visit', async () => {
  api.on(RECORDS, offline, records);
  await open();
  await vi.waitFor(() => {
    expect(control('Try again')).toBeDefined();
  });
  scrollPageTo(50);

  click('Try again');

  await recordsShown();
  expect(scrollY).toBe(50);
});

it('stays where the shopper scrolled to while the records were loading', async () => {
  const answer = held(records);
  api.on(RECORDS, records, answer.answer);
  await open(await visitAndLeave(4666));

  scrollPageTo(120);
  answer.release();

  await recordsShown();
  expect(scrollY).toBe(120);
});

// Edge case: moving would take the field, and on a phone the keyboard, out of view.
it('stays at the form when the shopper is already using it', async () => {
  const answer = held(records);
  api.on(RECORDS, records, answer.answer);
  await open(await visitAndLeave(4666));

  field('Search artist or title').focus();
  answer.release();

  await recordsShown();
  expect(scrollY).toBe(0);
});

it('leaves the position alone when the browser restores the page from memory', async () => {
  api.on(RECORDS, records);
  await visitAndLeave(4666);
  // Not where it was left, so a move by the page would show.
  scrollPageTo(300);

  showAgain(true);

  expect(scrollY).toBe(300);
});

it('shows the records when the browser blocks the storage', async () => {
  api.on(RECORDS, records);
  vi.spyOn(window, 'sessionStorage', 'get').mockImplementation(() => {
    throw new DOMException('Blocked', 'SecurityError');
  });

  await open(await visitAndLeave(4666));

  await recordsShown();
  expect(scrollY).toBe(0);
});
