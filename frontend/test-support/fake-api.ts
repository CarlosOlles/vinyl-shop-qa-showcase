/**
 * The API as the DOM tests see it: a stand-in for `fetch`, so everything above it
 * (API client, cart store, page) is the real code. Requests are written as text,
 * `PUT /api/carts/1/items/42 {"quantity":2}`, so a test reads like the traffic.
 *
 * It lives outside `src/` so that test support neither ships nor counts as covered
 * code (vitest.config.ts).
 */
import type { Cart, CartItem } from '../src/api/cart';
import type { RecordSummary } from '../src/api/records';

export type Answer = () => Response | Promise<Response>;

export class FakeApi {
  /** Every request, in the order they were sent. */
  readonly requests: string[] = [];
  /** Requests no test prepared an answer for; the pages would show them as errors. */
  readonly unexpected: string[] = [];
  private readonly answers = new Map<string, Answer[]>();

  /** Prepares answers for a request, used in order; the last one is repeated. */
  on(request: string, ...answers: Answer[]): this {
    this.answers.set(request, answers);
    return this;
  }

  /** The requests that change something. */
  changes(): string[] {
    return this.requests.filter((request) => !request.startsWith('GET '));
  }

  readonly fetch = async (url: string, init: RequestInit = {}): Promise<Response> => {
    const target = `${init.method ?? 'GET'} ${url}`;
    this.requests.push(typeof init.body === 'string' ? `${target} ${init.body}` : target);
    const answers = this.answers.get(target);
    const answer = answers !== undefined && answers.length > 1 ? answers.shift() : answers?.[0];
    if (answer === undefined) {
      this.unexpected.push(target);
      throw new Error(`No answer prepared for ${target}`);
    }
    return answer();
  };
}

export function ok(body: unknown): Answer {
  return () => Response.json(body);
}

/** An error as the API sends it (docs/api-conventions.md, section 7). */
export function problem(status: number, detail: string): Answer {
  return () =>
    new Response(JSON.stringify({ title: 'Error', status, detail }), {
      status,
      headers: { 'Content-Type': 'application/problem+json' },
    });
}

/** What `fetch` does when there is no connection. */
export const offline: Answer = () => Promise.reject(new TypeError('Failed to fetch'));

/** An answer that waits for `release`, to look at the page while a request is on its way. */
export function held(answer: Answer): { answer: Answer; release: () => void } {
  let release = (): void => undefined;
  const released = new Promise<void>((resolve) => {
    release = resolve;
  });
  return {
    answer: () => released.then(answer),
    release: () => {
      release();
    },
  };
}

export const CART_ID = '3f0b6c1e-8a4d-4f7e-9d2a-5b1c7e9a0d44';

export const kindOfBlue: RecordSummary = {
  id: 42,
  artist: 'Miles Davis',
  title: 'Kind of Blue',
  year: 1959,
  label: 'Columbia',
  style: 'Jazz',
  format: 'LP',
  price: '19.99',
  stock: 3,
};

export const laLeyenda: RecordSummary = {
  id: 7,
  artist: 'Camarón de la Isla',
  title: 'La leyenda del tiempo',
  year: 1979,
  label: 'Philips',
  style: 'Flamenco',
  format: 'LP',
  price: '24.50',
  stock: 0,
};

/** One line of a cart. The line total is written out by the test, as the API would send it. */
export function cartItem(record: RecordSummary, quantity: number, lineTotal: string): CartItem {
  const { id, artist, title, price } = record;
  return { recordId: id, artist, title, price, quantity, lineTotal };
}

/** A cart without a discount code, so its total is also its subtotal. */
export function cart(total: string, ...items: CartItem[]): Cart {
  return {
    id: CART_ID,
    items,
    subtotal: total,
    discountCode: null,
    discountCodeExpired: false,
    discount: '0.00',
    total,
  };
}

/** The same cart with a discount code. The amounts are written out by the test, as above. */
export function withCode(before: Cart, code: string, discount: string, total: string): Cart {
  return { ...before, discountCode: code, discount, total };
}

/** The same cart with a discount code that has expired, so it takes nothing off. */
export function withExpiredCode(before: Cart, code: string): Cart {
  return { ...before, discountCode: code, discountCodeExpired: true };
}
