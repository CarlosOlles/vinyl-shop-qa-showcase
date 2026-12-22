/**
 * Runs once before the contract tests (`globalSetup` of the `pact` project in
 * vitest.config.ts): deletes the generated contracts, so every run rebuilds them.
 *
 * Pact merges into an existing file and never drops anything from it, so an
 * interaction that was renamed or removed here would stay in the contract and
 * the provider would keep being verified against it. The Pact docs advise the same:
 * https://github.com/pact-foundation/pact-js/blob/master/docs/consumer.md
 *
 * Consequence: a failed or filtered run (`-t`, one file) leaves an incomplete
 * contract in the working tree. Run the whole suite before committing it.
 */
import { rmSync } from 'node:fs';
import { resolve } from 'node:path';

/** Where the contracts are written and committed (D11). */
export const pactDir = resolve(import.meta.dirname, '../../pacts');

export default function deleteGeneratedPacts(): void {
  rmSync(pactDir, { recursive: true, force: true });
}
