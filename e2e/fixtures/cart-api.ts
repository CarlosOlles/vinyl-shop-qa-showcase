/**
 * Prepares carts through the API: the state a test starts from is not what it
 * tests, and clicking it together would be slower and fail for other reasons.
 *
 * Written against the API's public contract (docs/api-conventions.md, section 8)
 * and not importing the frontend's client, so the setup cannot share its bugs.
 */
import type { APIRequestContext, APIResponse } from '@playwright/test';

export interface SeedItem {
  /** Exact title of a record of the catalogue seed (V3__seed_catalogue.sql). */
  title: string;
  /** At most the stock in the seed: the shop refuses more (Task 83). */
  quantity: number;
}

export interface Cart {
  id: string;
  items: { recordId: number; title: string; quantity: number }[];
}

/** Creates a cart with these records, in this order. */
export async function createCart(
  request: APIRequestContext,
  items: readonly SeedItem[],
): Promise<Cart> {
  let cart = await json<Cart>(await request.post('/api/carts'));
  for (const { title, quantity } of items) {
    const recordId = await findRecordId(request, title);
    cart = await json<Cart>(
      await request.post(`/api/carts/${cart.id}/items`, { data: { recordId, quantity } }),
    );
  }
  return cart;
}

/** Tests name records by title, because an id in a test says nothing to its reader. */
async function findRecordId(request: APIRequestContext, title: string): Promise<number> {
  const page = await json<{ content: { id: number; title: string }[] }>(
    await request.get('/api/records', { params: { q: title } }),
  );
  const record = page.content.find((candidate) => candidate.title === title);
  if (record === undefined) {
    throw new Error(`Test setup: no record is titled "${title}"`);
  }
  return record.id;
}

/** The body of a successful answer; stops the test at the setup step that failed. */
async function json<T>(response: APIResponse): Promise<T> {
  if (!response.ok()) {
    throw new Error(
      `Test setup: ${response.url()} answered ${String(response.status())}: ${await response.text()}`,
    );
  }
  return (await response.json()) as T;
}
