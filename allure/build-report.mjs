/**
 * Builds the public test report from the results of a full regression:
 *
 *   build/test-report/index.html    links to the two reports
 *   build/test-report/allure/       every test, with categories, history and trends
 *   build/test-report/pyramid/      the page of .github/scripts/test-pyramid-report.mjs, with
 *                                   a link to the Allure report
 *
 *   npm --prefix allure ci && node allure/build-report.mjs
 *
 * Allure does not read the raw results but a copy made here, for two reasons. The report is
 * public and the raw files name the machine and its folders. And each tool describes its
 * tests in its own way, so the layer of the pyramid is added to group them all alike.
 *
 * Failed tests do not stop it: showing them is what the report is for. test-summary.mjs is
 * what fails the nightly.
 */
import { execFileSync } from 'node:child_process';
import {
  copyFileSync,
  existsSync,
  mkdirSync,
  readdirSync,
  readFileSync,
  rmSync,
  writeFileSync,
} from 'node:fs';
import { homedir } from 'node:os';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { readPyramid, toHtml } from '../.github/scripts/test-pyramid-report.mjs';
import { NIGHTLY_LAYERS, readLayers } from '../.github/scripts/test-summary.mjs';

const RESULTS = 'build/allure-results';
const SITE = 'build/test-report';
const HISTORY = 'build/allure-history/history.jsonl';

/** Where the adapters write. The API smoke tests are left out: the regression repeats them. */
const SOURCES = [
  'frontend/allure-results',
  'app/build/allure-results/test',
  'app/build/allure-results/openApiDiff',
  'app/build/allure-results/contractTest',
  'app/build/allure-results/openApiExport',
  'api-tests/build/allure-results/apiRegressionTest',
  'e2e/allure-results',
];

const labelOf = (result, name) => result.labels.find((label) => label.name === name)?.value;

function findLayer(result, javaLayers) {
  switch (labelOf(result, 'framework')) {
    case 'vitest':
      return result.fullName.includes('.pact.test.ts') ? 'Contract' : 'Unit (frontend)';
    case 'playwright':
      return 'UI E2E';
    default:
      return javaLayers.get(labelOf(result, 'testClass')) ?? 'Unknown layer';
  }
}

/** Matches a folder with either slash, alone or in a file:// address, and the slash after it. */
function folderPattern(folder) {
  const parts = folder.split(/[\\/]/).map((part) => part.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
  return `(?:file:///?)?${parts.join('[\\\\/]')}`;
}

function shortenPaths(value, { root, home }) {
  const inRoot = new RegExp(`${folderPattern(root)}(?:[\\\\/]|\\b)`, 'g');
  const inHome = new RegExp(`${folderPattern(home)}\\b`, 'g');
  // As a reviver it reaches every text of the result, however deep the steps go.
  return JSON.parse(JSON.stringify(value), (_, item) =>
    typeof item === 'string' ? item.replace(inRoot, '').replace(inHome, '~') : item,
  );
}

/**
 * Only what a person can look at. A Playwright trace holds all the requests, headers and
 * paths of the test; it stays in the artifact reports-e2e of the run.
 */
const isPublic = ({ type = '' }) => /^(image|video)\//.test(type);

const withPublicAttachments = (item) => ({
  ...item,
  attachments: (item.attachments ?? []).filter(isPublic),
  steps: (item.steps ?? []).map(withPublicAttachments),
});

/** One Allure result as it is published. */
export function prepareResult(result, { root, home, javaLayers }) {
  const labels = result.labels.filter(({ name }) => !['host', 'thread', 'layer'].includes(name));
  labels.push({ name: 'layer', value: findLayer(result, javaLayers) });
  // The Vitest adapter records every attempt of vi.waitFor as a step, so a test that passed
  // would show failed steps.
  const steps = labelOf(result, 'framework') === 'vitest' ? [] : result.steps;
  return shortenPaths(withPublicAttachments({ ...result, labels, steps }), { root, home });
}

/** The files a prepared result needs, those of its steps included. */
export const attachmentFiles = ({ attachments, steps }) => [
  ...attachments.map(({ source }) => source),
  ...steps.flatMap(attachmentFiles),
];

/** Copies the results for Allure and returns how many each source had. */
function prepareResults(root) {
  const javaLayers = new Map(
    readLayers(root, NIGHTLY_LAYERS).flatMap(({ name, tests }) =>
      tests.map((test) => [test.suite, name]),
    ),
  );
  const context = { root, home: homedir(), javaLayers };
  rmSync(RESULTS, { recursive: true, force: true });
  mkdirSync(RESULTS, { recursive: true });
  return SOURCES.map((folder) => {
    // Only the results. Allure would also read files such as environment.properties.
    const files = existsSync(folder)
      ? readdirSync(folder).filter((file) => file.endsWith('-result.json'))
      : [];
    for (const file of files) {
      const result = prepareResult(JSON.parse(readFileSync(join(folder, file), 'utf8')), context);
      writeFileSync(join(RESULTS, file), JSON.stringify(result));
      for (const source of attachmentFiles(result).map((name) => basename(name))) {
        if (existsSync(join(folder, source)))
          copyFileSync(join(folder, source), join(RESULTS, source));
      }
    }
    return { folder, count: files.length };
  });
}

/**
 * Allure 3 puts Google Analytics in every report and has no option against it. The visitors
 * of this page never agreed to that, so the scripts are taken out.
 */
export function removeAnalytics(html) {
  const cleaned = html
    .replace(/<script\b[^>]*googletagmanager[^>]*><\/script>\s*/g, '')
    .replace(/<script>(?:(?!<\/script>)[^])*\bgtag\((?:(?!<\/script>)[^])*<\/script>\s*/g, '');
  if (/googletagmanager|google-analytics|\bgtag\(/.test(cleaned)) {
    throw new Error('The report still has Google Analytics: adapt removeAnalytics()');
  }
  return cleaned;
}

/**
 * The numbers of the pyramid page, or nothing when a test belongs to no layer. test-summary
 * fails the nightly for that; the Allure report is still worth publishing.
 */
function readPyramidOrWarn(root) {
  try {
    return readPyramid(root);
  } catch (error) {
    console.log(`::warning::The report has no test pyramid: ${error.message}`);
    return undefined;
  }
}

/** The entry page. No date of its own besides the run, no script and no external file. */
export function toIndexPage({ commit, date, repository, runId, hasPyramid }) {
  const link = (path, text) => (repository ? `<a href="${repository}/${path}">${text}</a>` : text);
  const time = `${date.toISOString().slice(0, 16).replace('T', ' ')} UTC`;
  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Test reports | Vinyl Shop</title>
<style>
  /* The colours of the shop, as on the pyramid page. */
  :root {
    color-scheme: light dark;
    --text: #1f1f1f; --muted: #555; --bg: #fafaf7; --accent: #8a2c0d;
    font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
    line-height: 1.5; color: var(--text); background: var(--bg);
  }
  @media (prefers-color-scheme: dark) {
    :root { --text: #efefef; --muted: #b0b0b0; --bg: #191919; --accent: #e07a55; }
  }
  body { max-width: 40rem; margin: 0 auto; padding: 1.5rem 1rem; }
  h1 { margin: 0; font-size: 1.75rem; }
  li { margin: 1rem 0; }
  a { color: var(--accent); }
  :focus-visible { outline: 3px solid var(--accent); outline-offset: 2px; }
  .muted { color: var(--muted); }
</style>
</head>
<body>
<main>
  <h1>Test reports</h1>
  <p class="muted">Vinyl Shop, full regression of commit ${link(`commit/${commit}`, `<code>${commit.slice(0, 7)}</code>`)}, <time datetime="${date.toISOString()}">${time}</time>${runId ? `, ${link(`actions/runs/${runId}`, 'pipeline run')}` : ''}</p>
  <ul>
    <li><a href="allure/">Allure report</a>: every test by layer, the failures by category, and the history of the last runs.</li>
    <li>${hasPyramid ? '<a href="pyramid/">Test pyramid</a>: how many tests each layer has.' : 'Test pyramid: not available for this run.'}</li>
  </ul>
</main>
</body>
</html>
`;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const root = join(import.meta.dirname, '..');
  process.chdir(root);
  const { GITHUB_SHA, GITHUB_REPOSITORY, GITHUB_RUN_ID, GITHUB_SERVER_URL } = process.env;

  const sources = prepareResults(root);
  for (const { folder, count } of sources) {
    // A job that failed early leaves none, and the others are still worth a report. The
    // ::warning:: makes GitHub show it on the page of the run.
    console.log(
      count > 0 ? `${count} results from ${folder}` : `::warning::No Allure results in ${folder}`,
    );
  }
  if (sources.every(({ count }) => count === 0)) throw new Error('There are no Allure results');

  rmSync(SITE, { recursive: true, force: true });
  const allure = 'allure/node_modules/allure/cli.js';
  execFileSync(process.execPath, [allure, 'generate', RESULTS, '--config', 'allure/allurerc.mjs'], {
    stdio: 'inherit',
  });

  const page = `${SITE}/allure/index.html`;
  writeFileSync(page, removeAnalytics(readFileSync(page, 'utf8')));
  // Published too: a second place to get the history from, which does not expire.
  copyFileSync(HISTORY, `${SITE}/allure/history.jsonl`);

  const run = {
    commit: GITHUB_SHA || execFileSync('git', ['rev-parse', 'HEAD'], { encoding: 'utf8' }).trim(),
    date: new Date(),
    repository: GITHUB_REPOSITORY && `${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}`,
    runId: GITHUB_RUN_ID,
  };
  const pyramid = readPyramidOrWarn(root);
  if (pyramid) {
    mkdirSync(`${SITE}/pyramid`);
    writeFileSync(`${SITE}/pyramid/index.html`, toHtml(pyramid, { ...run, allure: '../allure/' }));
  }
  writeFileSync(`${SITE}/index.html`, toIndexPage({ ...run, hasPyramid: Boolean(pyramid) }));
  console.log(`Wrote ${SITE}/index.html`);
}
