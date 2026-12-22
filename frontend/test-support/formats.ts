/**
 * The two lists of formats that must stay equal, read from the files that hold them.
 * Both functions throw when the file no longer has the expected shape, so a test
 * cannot pass by comparing nothing.
 */
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const frontend = resolve(import.meta.dirname, '..');

/** The values the API accepts in the `format` filter of `GET /api/records`. */
export function contractFormats(): string[] {
  // A pattern and not a YAML parser, to avoid a dependency for one list. The file is
  // generated, so its layout is stable.
  return valuesIn(
    '../docs/openapi.yaml',
    / name: format\n(?: +(?!- )\S.*\n)* +enum:\n((?: +- \w+\n)+)/,
    /- (\w+)/g,
  );
}

/**
 * The values the page keeps when it reads a format from the form or the address.
 * Read from the source because the page does not export the list, and no input can
 * show a value that is in it by mistake.
 */
export function pageFormats(): string[] {
  return valuesIn('src/state/query.ts', /const FORMATS\b[^=]*= \[([^\]]+)\]/, /'([^']+)'/g);
}

function valuesIn(file: string, list: RegExp, value: RegExp): string[] {
  // Windows checkouts may have CRLF line endings.
  const text = readFileSync(resolve(frontend, file), 'utf8').replaceAll('\r\n', '\n');
  const values = [...(list.exec(text)?.[1] ?? '').matchAll(value)].map((match) => match[1] ?? '');
  if (values.length === 0) throw new Error(`No list of formats found in ${file}`);
  return values;
}
