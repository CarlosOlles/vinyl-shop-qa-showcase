/**
 * The test pyramid of the repository as one HTML page: how many tests each layer has, how
 * many cases they ran and how those ended.
 *
 *   node .github/scripts/test-pyramid-report.mjs    writes build/test-pyramid/index.html
 *
 * Reads the reports of a nightly run, or of the same suites run locally, through the
 * parser of test-summary.mjs. No number is kept by hand, so none can go stale.
 *
 * The rule that gives each test its layer is in docs/test-strategy.md ("Test pyramid
 * report"). A test that matches no layer stops the script before it writes the page: a
 * test missing from a pyramid cannot be seen by looking at it. A failed or skipped test
 * does not stop it, because the page has to show that. Failing the pipeline for those is
 * the job of test-summary.mjs.
 *
 * No dependencies on purpose, like the scripts next to it.
 */
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { countResults, LAYERS, NIGHTLY_LAYERS, readJavaSource, readLayers } from './test-summary.mjs';

const PAGE = 'build/test-pyramid/index.html';
const PLAYWRIGHT_REPORT = 'e2e/test-results/results.json';

/**
 * From the top of the pyramid down. `tier` is the layer of the pyramid; two tiers have
 * two kinds of test, which the table keeps apart. `from` is the layer of test-summary.mjs
 * and `annotation` the Spring annotation that picks the tests of that layer.
 */
const PYRAMID = [
  { tier: 'UI E2E', name: 'UI E2E', from: 'UI E2E' },
  { tier: 'API E2E', name: 'API E2E', from: 'API E2E' },
  { tier: 'Contract', name: 'Contract', from: 'Contract' },
  { tier: 'Service integration', name: 'Service integration', from: 'Integration', annotation: 'SpringBootTest' },
  { tier: 'Integration slices', name: 'Integration slice, data', from: 'Integration', annotation: 'DataJpaTest' },
  { tier: 'Integration slices', name: 'Integration slice, web', from: 'Integration', annotation: 'WebMvcTest' },
  { tier: 'Unit', name: 'Unit, backend', from: 'Unit (backend)' },
  { tier: 'Unit', name: 'Unit, frontend', from: 'Unit (frontend)' },
];

/**
 * Signs that a class is more than a unit test: any other @...Test annotation on the class
 * (another Spring slice, or one of our own), a Spring context, a container, or a base
 * class, whose annotations it would inherit unseen.
 */
const NOT_A_UNIT_TEST =
  /^@\w+Test\b|^import (static )?org\.(springframework\.test\.context|springframework\.boot(\.\w+)*\.test|testcontainers)\.|^[\w ]*\bclass \w+(<.*>)? extends /m;

/** The Spring annotation that decides the layer of a class of :app, or none for a unit test. */
function springAnnotation(root, className) {
  const source = readJavaSource(root, className);
  const known = PYRAMID.map((layer) => layer.annotation).filter(
    (annotation) => annotation && new RegExp(`^@${annotation}\\b`, 'm').test(source),
  );
  if (known.length > 1 || (known.length === 0 && NOT_A_UNIT_TEST.test(source))) {
    throw new Error(
      `${className} matches ${known.length > 1 ? 'more than one' : 'no'} layer of the pyramid: ` +
        'see "Test pyramid report" in docs/test-strategy.md',
    );
  }
  return known[0];
}

/** A new Gradle test task writes a new folder, which no layer would read. */
function refuseUnknownSuites(root) {
  const known = LAYERS.flatMap((layer) => layer.reports);
  for (const folder of ['app/build/test-results', 'api-tests/build/test-results']) {
    if (!existsSync(join(root, folder))) continue;
    for (const suite of readdirSync(join(root, folder)).map((name) => `${folder}/${name}`)) {
      if (!known.includes(suite)) throw new Error(`The suite ${suite} belongs to no layer of the pyramid`);
    }
  }
}

/** Tests as they are written: annotated methods, and calls to it() or test(). */
const JAVA_TEST = /^\s*@(Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b/gm;
const VITEST_TEST = /^\s*(it|test)(\.\w+)*(<.*>)?\(/gm;

/**
 * How many tests a file has. The JUnit reports only list cases, and the name of a
 * parameterised case does not say which method it comes from, so the source has to.
 */
function countWritten(root, file, cases) {
  const written = file.endsWith('.ts')
    ? readFileSync(join(root, 'frontend', file), 'utf8').match(VITEST_TEST)
    : readJavaSource(root, file).match(JAVA_TEST);
  const count = written?.length ?? 0;
  // A test runs at least one case, unless its file failed before the tests started (an
  // import, a @BeforeAll): the report then has one failed case for all of them. Anything
  // else means a form of test not known above.
  const failed = cases.some((test) => test.status === 'failed');
  if (count === 0 || (count > cases.length && !failed)) {
    throw new Error(`${file} ran ${cases.length} cases, but ${count} tests were found in its source`);
  }
  return count;
}

/** Playwright lists a test once, as a `spec`, with one result per browser. */
const countSpecs = ({ suites = [] }) =>
  suites.reduce((sum, suite) => sum + (suite.specs?.length ?? 0) + countSpecs(suite), 0);

function countTests(root, { from, tests }) {
  if (from === 'UI E2E') {
    const report = join(root, PLAYWRIGHT_REPORT);
    return existsSync(report) ? countSpecs(JSON.parse(readFileSync(report, 'utf8'))) : 0;
  }
  // @Nested classes have reports of their own, but share the file of the outer class.
  const casesByFile = Map.groupBy(tests, (test) => test.suite.replace(/\$.*/, ''));
  return [...casesByFile].reduce((sum, [file, cases]) => sum + countWritten(root, file, cases), 0);
}

/** The numbers of every layer, top first. Throws when a test belongs to no layer. */
export function readPyramid(root) {
  refuseUnknownSuites(root);
  // As in the nightly: apiRegressionTest includes the API smoke tests.
  const layers = new Map(readLayers(root, NIGHTLY_LAYERS).map((layer) => [layer.name, layer]));
  return PYRAMID.map(({ tier, name, from, annotation }) => {
    const { tests: all, emptyReports } = layers.get(from);
    const tests = ['Integration', 'Unit (backend)'].includes(from)
      ? all.filter((test) => springAnnotation(root, test.suite) === annotation)
      : all;
    return {
      tier,
      name,
      tests: countTests(root, { from, tests }),
      ...countResults({ tests }),
      complete: emptyReports.length === 0 && tests.length > 0,
    };
  });
}

const sum = (layers, key) => layers.reduce((total, layer) => total + layer[key], 0);
const plural = (count, noun) => `${count} ${noun}${count === 1 ? '' : 's'}`;

function describeOutcome(layers) {
  const problems = ['failed', 'flaky', 'skipped']
    .filter((status) => sum(layers, status) > 0)
    .map((status) => `${sum(layers, status)} ${status}`);
  const missing = layers.filter((layer) => !layer.complete).map((layer) => layer.name);
  const sentences = [];
  if (problems.length > 0) sentences.push(`${problems.join(', ')}.`);
  if (missing.length > 0) sentences.push(`No complete results from: ${missing.join('; ')}.`);
  return sentences.length > 0 ? sentences.join(' ') : `All ${sum(layers, 'run')} cases passed.`;
}

/**
 * The page. Everything it needs is in the file, because it is opened from a downloaded
 * artifact. It becomes public, so it shows numbers and never test output or file paths.
 * `allure` is the address of the Allure report, for the copy that allure/build-report.mjs
 * puts next to it.
 */
export function toHtml(layers, { commit, date, repository, runId, allure }) {
  const tiers = [...Map.groupBy(layers, (layer) => layer.tier)].map(([name, parts]) => ({
    name,
    tests: sum(parts, 'tests'),
    run: sum(parts, 'run'),
  }));
  const widest = Math.max(1, ...tiers.map((tier) => tier.tests));
  const link = (path, text) => (repository ? `<a href="${repository}/${path}">${text}</a>` : text);
  const day = date.toLocaleDateString('en-GB', { dateStyle: 'long', timeZone: 'UTC' });

  const bars = tiers.map(
    ({ name, tests, run }) => `      <li>
        <span class="tier">${name}</span>
        <span class="track" aria-hidden="true"><span class="bar" style="width: ${+((tests / widest) * 100).toFixed(1)}%"></span></span>
        <span class="count">${plural(tests, 'test')}, ${plural(run, 'case')}</span>
      </li>`,
  );
  const columns = ['tests', 'run', 'passed', 'failed', 'flaky', 'skipped'];
  const cells = (numbers) =>
    columns
      .map((key) => {
        const attention = ['failed', 'flaky', 'skipped'].includes(key) && numbers[key] > 0;
        return `<td${attention ? ' class="attention"' : ''}>${numbers[key]}</td>`;
      })
      .join('');
  const rows = layers.map((layer) => `        <tr><th scope="row">${layer.name}</th>${cells(layer)}</tr>`);
  const total = Object.fromEntries(columns.map((key) => [key, sum(layers, key)]));

  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Test pyramid | Vinyl Shop</title>
<style>
  /* The colours of the shop (frontend/src/styles.css), and a dark version of them. */
  :root {
    color-scheme: light dark;
    --text: #1f1f1f; --muted: #555; --bg: #fafaf7; --border: #d6d6d0; --accent: #8a2c0d; --error: #a10f0f;
    font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
    line-height: 1.5; color: var(--text); background: var(--bg);
  }
  @media (prefers-color-scheme: dark) {
    :root { --text: #efefef; --muted: #b0b0b0; --bg: #191919; --border: #474747; --accent: #e07a55; --error: #ff9b9b; }
  }
  body { max-width: 56rem; margin: 0 auto; padding: 1.5rem 1rem; }
  h1 { margin: 0; font-size: 1.75rem; }
  h2 { margin: 2rem 0 0.5rem; font-size: 1.25rem; }
  p { margin: 0.5rem 0; }
  a { color: var(--accent); }
  :focus-visible { outline: 3px solid var(--accent); outline-offset: 2px; }
  .muted { color: var(--muted); }
  .outcome { font-weight: 600; }
  .pyramid { list-style: none; margin: 1rem 0; padding: 0; }
  .pyramid li { display: grid; grid-template-columns: 10rem 1fr 10rem; gap: 1rem; align-items: center; padding: 0.25rem 0; }
  .track { display: flex; justify-content: center; }
  .bar { height: 1.5rem; border-radius: 4px; background: var(--accent); forced-color-adjust: none; }
  .scroll { overflow-x: auto; }
  table { width: 100%; border-collapse: collapse; }
  th, td { padding: 0.5rem; border-bottom: 1px solid var(--border); text-align: right; font-variant-numeric: tabular-nums; }
  th:first-child { text-align: left; }
  tbody th { font-weight: 400; }
  tfoot { font-weight: 600; }
  .attention { color: var(--error); font-weight: 700; }
  /* Narrow screens: the names and the numbers above the bar, which gets the full width. */
  @media (max-width: 40rem) {
    .pyramid li { grid-template-columns: 1fr auto; gap: 0.25rem 1rem; }
    .track { grid-area: 2 / 1 / auto / span 2; }
  }
</style>
</head>
<body>
<main>
  <h1>Test pyramid</h1>
  <p class="muted">Vinyl Shop, commit ${link(`commit/${commit}`, `<code>${commit.slice(0, 7)}</code>`)}, <time datetime="${date.toISOString()}">${day}, ${date.toISOString().slice(11, 16)} UTC</time>${runId ? `, ${link(`actions/runs/${runId}`, 'pipeline run')}` : ''}</p>
  <p class="outcome">${describeOutcome(layers)}</p>${allure ? `\n  <p><a href="${allure}">Every test, in the Allure report</a></p>` : ''}

  <h2>Tests per layer</h2>
  <p class="muted">The width of a bar is the number of tests. A test with several sets of data runs one case for each.</p>
  <ul class="pyramid" role="list">
${bars.join('\n')}
  </ul>

  <h2>Results of this run</h2>
  <div class="scroll" role="region" aria-label="Results of this run" tabindex="0">
    <table>
      <thead>
        <tr><th scope="col">Layer</th><th scope="col">Tests</th><th scope="col">Cases run</th><th scope="col">Passed</th><th scope="col">Failed</th><th scope="col">Flaky</th><th scope="col">Skipped</th></tr>
      </thead>
      <tbody>
${rows.join('\n')}
      </tbody>
      <tfoot>
        <tr><th scope="row">Total</th>${cells(total)}</tr>
      </tfoot>
    </table>
  </div>
  <p class="muted">Passed, failed, flaky and skipped count cases. A flaky case passed on a retry. A skipped one did not run.</p>
</main>
</body>
</html>
`;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const { GITHUB_SHA, GITHUB_REPOSITORY, GITHUB_RUN_ID, GITHUB_SERVER_URL } = process.env;
  const layers = readPyramid(process.cwd());
  const html = toHtml(layers, {
    // GitHub sets these. On a developer's machine the page has no links.
    commit: GITHUB_SHA || execFileSync('git', ['rev-parse', 'HEAD'], { encoding: 'utf8' }).trim(),
    date: new Date(),
    repository: GITHUB_REPOSITORY && `${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}`,
    runId: GITHUB_RUN_ID,
  });
  mkdirSync(dirname(PAGE), { recursive: true });
  writeFileSync(PAGE, html);
  console.log(`Wrote ${PAGE}: ${sum(layers, 'tests')} tests, ${sum(layers, 'run')} cases`);
}
