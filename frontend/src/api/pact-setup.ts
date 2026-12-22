/**
 * What the Pact consumer tests share: the contract's participants, the way to
 * point the API client at the mock server, and the matchers for formats the
 * whole API has in common (docs/api-conventions.md). Test support only; no page
 * imports it, so it never reaches the bundle.
 *
 * Two rules keep the contract useful:
 *
 * - Requests are matched exactly, because they are what this frontend really
 *   sends. Responses are matched by type and format, so the provider is free to
 *   answer with any data.
 * - Every matcher gets an example. Without one, Pact makes up a random value and
 *   the committed contract would change on every run.
 *
 * Matchers: https://github.com/pact-foundation/pact-js/blob/master/docs/matching.md
 */
import { MatchersV3, PactV4 } from '@pact-foundation/pact';
import { pactDir } from './pact-global-setup';

const { fromProviderState, regex } = MatchersV3;

/** Specification V4, the default of `PactV4`; pact-jvm reads it (Task 29). */
export const pact = new PactV4({
  consumer: 'vinyl-shop-frontend',
  provider: 'vinyl-shop-api',
  dir: pactDir,
  logLevel: 'warn',
});

/**
 * A `fetch` that sends the client's same-origin URLs (`/api/...`) to the mock
 * server. In the browser the page's origin does this; Node has none.
 */
export function fetchFrom(origin: string): typeof fetch {
  return (input, init) =>
    fetch(input instanceof Request ? input : new URL(input.toString(), origin), init);
}

/** What the client sends with every request. */
export const acceptJson = { Accept: 'application/json' };

/** The ids the provider states return, by the name they return them under. */
type InjectedId = 'cartId' | 'recordId';

/**
 * A request path with ids only the provider knows. The mock server expects
 * `example`; the provider test replaces each `${name}` in `expression` with the
 * value of that name returned by the provider state.
 */
export function injectedPath(expression: string, example: string) {
  return injected(expression, example);
}

/**
 * An id only the provider knows, as a value in a JSON body. It takes the bare
 * name, not `${name}`: pact-jvm turns an expression into text, so the API would
 * get `"42"` and refuse it, while a name gives the value with the type the
 * provider state returned. Only the provider verification can notice the
 * difference, hence the type that allows nothing but a name.
 * https://github.com/pact-foundation/pact-jvm/blob/4_7_7/consumer/README.md#having-values-injected-from-provider-state-callbacks
 */
export function injectedValue(name: InjectedId, example: string | number) {
  return injected(name, example);
}

/**
 * `fromProviderState` alone matches by type, and for a path that means any path
 * at all: a client calling a wrong URL would still pass. Hence the equality
 * matcher in its place; the generator, which the provider uses, is kept.
 */
function injected<T extends string | number>(expression: string, example: T) {
  return { ...fromProviderState(expression, example), 'pact:matcher:type': 'equality' };
}

/**
 * An amount: a decimal string with exactly two decimals. The pages show it as it
 * is, and OpenAPI only says `string`, so this is the one check that stops "19.9"
 * (docs/api-conventions.md, section 4).
 */
export function money(example: string) {
  return regex('^\\d+\\.\\d{2}$', example);
}

/**
 * A string with something in it. Anchored, because the provider's matcher
 * (pact-jvm) tests the whole value while the mock server searches inside it.
 */
function text(example: string) {
  return regex('^.*\\S.*$', example);
}

/**
 * Headers of an error. The client reads `detail` only from a body with this
 * content type; a charset parameter does not matter to it.
 */
export const problemHeaders = {
  'Content-Type': regex('^application/problem\\+json(;.*)?$', 'application/problem+json'),
};

/**
 * The Problem Details members the client uses. The others (`status`, `instance`)
 * are left out on purpose: a contract holds what the consumer relies on. The
 * wording is free (docs/api-conventions.md, section 7).
 */
export function problemBody(title: string, detail: string) {
  return { title: text(title), detail: text(detail) };
}
