/**
 * Checks docs/traceability.md against the tests it names, because a test can be renamed or
 * deleted without anybody thinking of the document.
 *
 *   node .github/scripts/traceability-check.mjs    fails and prints every problem
 *
 * It checks that every linked file exists, that every test named in the detailed tables is
 * written in its file, and that the summary table has the numbers of the detailed ones. It
 * cannot tell whether a test proves its scenario, or whether it is under the right layer:
 * that stays with the review.
 *
 * It reads the source of the tests and not their reports, so it needs no build and runs in
 * the first job of the pipeline. No dependencies on purpose, like the scripts next to it.
 */
import { existsSync, readFileSync } from 'node:fs';
import { join, posix } from 'node:path';
import { fileURLToPath } from 'node:url';

const DOCUMENT = 'docs/traceability.md';
const LAYERS = ['Unit', 'Slice', 'Service', 'Contract', 'API', 'UI'];
const SUMMARY_HEADER = `| Story | Scenarios | ${LAYERS.join(' | ')} |`;

/** One file and its tests: [`CartTest`][CartTest] `adds`, `removes` */
const REFERENCE = /\[`[^`]+`\]\[([^\]]+)\] (`[^`]+`(?:, `[^`]+`)*)/;
/** One layer of a scenario: **Unit:** and its references, separated by semicolons. */
const LAYER = new RegExp(`^\\*\\*(${LAYERS.join('|')}):\\*\\* ${REFERENCE.source}(?:; ${REFERENCE.source})*$`);

const read = (path) => readFileSync(path, 'utf8').replaceAll('\r\n', '\n');
const matches = (text, regex) => [...text.matchAll(new RegExp(regex, 'gm'))];

/** From a JUnit annotation to the name of the first method after it. */
const JAVA_TEST =
  /^[ \t]*@(?:Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b[^]*?^[ \t]*(?:[\w<>?,.]+ )+(\w+)\(/;
/**
 * it('title', ...) and test.each(...)('title', ...). Other forms, such as it.skip or
 * test.step, are left out on purpose: they are not tests that run.
 */
const TS_TEST = /^[ \t]*(?:it|test)(?:\.each\b[^]*?\))?\(\s*(['"`])((?:\\.|(?!\1)[^\\])*)\1\s*,/;

/** The names of the tests written in a file, as the document has to write them. */
function testNames(path) {
  // A test inside a block comment does not run. One after // never matches.
  const source = read(path).replace(/^[ \t]*\/\*[^]*?\*\//gm, '');
  return path.endsWith('.java')
    ? matches(source, JAVA_TEST).map((match) => match[1])
    : matches(source, TS_TEST).map((match) => match[2].replace(/\\(.)/g, '$1'));
}

/** The numbers of the check, and one line for each thing that is wrong. */
export function checkTraceability(root) {
  const document = read(join(root, DOCUMENT));
  const problems = [];
  const inRepository = (link) => posix.join(posix.dirname(DOCUMENT), link);

  // Files: the links in the text and the link definitions at the end, without web
  // addresses and links inside the document.
  const definitions = new Map(matches(document, /^\[([^\]]+)\]: (\S+)$/).map(([, id, link]) => [id, inRepository(link)]));
  const inlineLinks = matches(document, /\]\(([^)#:]+)[^):]*\)/).map((match) => inRepository(match[1]));
  for (const file of new Set([...inlineLinks, ...definitions.values()])) {
    if (!existsSync(join(root, file))) problems.push(`The file ${file} does not exist`);
  }

  // Tests, and the numbers of each story for the summary.
  const summary = [];
  let scenarios = 0;
  let references = 0;
  for (const section of document.split(/^## /m)) {
    const story = section.match(/^(.+) \(\[(#\d+)\]\((\S+)\)\)\n/);
    if (!story) continue;
    // The first two rows are the header and the line below it.
    const rows = matches(section, /^\|.*$/).slice(2).map(([row]) => row);
    const perLayer = new Map(LAYERS.map((layer) => [layer, 0]));
    for (const row of rows) {
      const [, scenario, tests] = row.match(/^\| (.+?) \| (.+) \|$/) ?? [null, row, ''];
      for (const part of tests.split('<br>')) {
        const layer = part.match(LAYER)?.[1];
        // Not skipped: what cannot be read would never be checked.
        if (!layer) {
          problems.push(`"${scenario}": cannot read "${part}"`);
          continue;
        }
        perLayer.set(layer, perLayer.get(layer) + 1);
        for (const [, id, names] of matches(part, REFERENCE)) {
          const file = definitions.get(id);
          const listed = names.slice(1, -1).split('`, `');
          references += listed.length;
          if (!file) problems.push(`"${scenario}": [${id}] has no link at the end of the document`);
          if (!file || !existsSync(join(root, file))) continue;
          const written = testNames(join(root, file));
          for (const name of listed.filter((test) => !written.includes(test))) {
            problems.push(`"${scenario}": there is no test "${name}" in ${file}`);
          }
        }
      }
    }
    scenarios += rows.length;
    summary.push(`| [${story[2]} ${story[1]}](${story[3]}) | ${[rows.length, ...perLayer.values()].join(' | ')} |`);
  }

  // Summary: the whole rows are compared, so a wrong title or link is found too.
  const [, table] = document.split(`${SUMMARY_HEADER}\n`);
  if (!table) problems.push(`Summary table: no header "${SUMMARY_HEADER}"`);
  else {
    const found = table.split('\n\n')[0].split('\n').slice(1);
    for (const row of summary.filter((expected) => !found.includes(expected))) {
      problems.push(`Summary table: the detailed tables give "${row}"`);
    }
    // A wrong row is already reported above, with the right numbers.
    const stories = summary.map((row) => row.split(' | ')[0]);
    for (const row of found.filter((candidate) => !stories.includes(candidate.split(' | ')[0]))) {
      problems.push(`Summary table: no detailed table for "${row}"`);
    }
  }
  return { scenarios, references, problems };
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const { scenarios, references, problems } = checkTraceability(process.cwd());
  if (problems.length > 0) {
    console.error(`${DOCUMENT} does not match the tests:\n${problems.map((problem) => `- ${problem}`).join('\n')}`);
    process.exitCode = 1;
  } else {
    console.log(`${DOCUMENT} is right: ${references} test references in ${scenarios} scenarios, and the summary table`);
  }
}
