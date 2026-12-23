/**
 * Builds the public test report from the results of a full regression:
 *
 *   build/test-report/index.html    shows and links the two reports
 *   build/test-report/screenshots/  their images for that page, when there is a browser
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
import { imagePath, takeScreenshots, VIEWPORT } from './screenshots.mjs';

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

/** The two reports, as the entry page presents them. */
const REPORTS = [
  {
    path: 'allure',
    name: 'Allure report',
    alt: 'First screen of the report: the result of the run and its tests by layer.',
    description: 'Every test by layer, the failures by category, and the history of the last runs.',
  },
  {
    path: 'pyramid',
    name: 'Test pyramid',
    alt: 'First screen of the page: a bar for each layer, as wide as its number of tests.',
    description: 'How many tests each layer has, and how many passed in this run.',
  },
];

const toScreenshot = ({ path, alt }) => `
        <span class="sleeve"><picture>
          <source srcset="${imagePath(path, 'dark')}" media="(prefers-color-scheme: dark)">
          <img src="${imagePath(path, 'light')}" alt="${alt}" width="${VIEWPORT.width}" height="${VIEWPORT.height}">
        </picture></span>`;

/**
 * The entry page. No date of its own besides the run, no script and no external file.
 * `screenshots` has the reports with images; the others keep their text link.
 */
export function toIndexPage({ commit, date, repository, runId, hasPyramid, screenshots }) {
  const link = (path, text) => (repository ? `<a href="${repository}/${path}">${text}</a>` : text);
  const time = `${date.toISOString().slice(0, 16).replace('T', ' ')} UTC`;
  const entries = REPORTS.map((report) => {
    if (report.path === 'pyramid' && !hasPyramid) {
      return `    <li>
      <h2>${report.name}</h2>
      <p>This page is not available for this run.</p>
    </li>`;
    }
    const screenshot = screenshots.includes(report.path) ? toScreenshot(report) : '';
    return `    <li>
      <a href="${report.path}/">
        <h2>${report.name}</h2>${screenshot}
      </a>
      <p>${report.description}</p>
    </li>`;
  });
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
    --text: #1f1f1f; --muted: #555; --bg: #fafaf7; --border: #d6d6d0; --accent: #8a2c0d;
    --vinyl: #1f1f1f; --groove: #474747;
    font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
    line-height: 1.5; color: var(--text); background: var(--bg);
  }
  @media (prefers-color-scheme: dark) {
    :root {
      --text: #efefef; --muted: #b0b0b0; --bg: #191919; --border: #474747; --accent: #e07a55;
      --vinyl: #333; --groove: #5c5c5c;
    }
  }
  body { max-width: 72rem; margin: 0 auto; padding: 1.5rem 1rem; }
  h1 { margin: 0; font-size: 2.25rem; line-height: 1.15; letter-spacing: -0.02em; }
  h2 { margin: 0; font-size: 1.375rem; line-height: 1.3; }
  p { margin: 0.5rem 0 0; }
  a { color: var(--accent); text-underline-offset: 0.15em; }
  :focus-visible { outline: 3px solid var(--accent); outline-offset: 4px; }
  .muted { color: var(--muted); }
  .reports {
    display: grid; grid-template-columns: repeat(auto-fit, minmax(min(24rem, 100%), 1fr));
    gap: 2.5rem 2rem; margin: 2.5rem 0 0; padding: 0; list-style: none;
  }
  .reports a { display: block; }
  .reports p { margin-top: 0.75rem; max-width: 60ch; }
  /* The screenshot is a record sleeve, with the record coming out behind it. The padding is
     the room for the record, so it never makes the page wider than the screen. */
  .sleeve { --out: clamp(1.25rem, 4vw, 2.5rem); display: block; position: relative; padding-right: var(--out); margin-top: 0.75rem; }
  .sleeve::before {
    content: ''; position: absolute; top: 3%; right: 0.5rem; height: 94%; aspect-ratio: 1; border-radius: 50%;
    background: repeating-radial-gradient(circle, var(--vinyl) 0 3px, var(--groove) 3px 4px);
    transition: transform 0.2s ease-out;
  }
  a:hover .sleeve::before, a:focus-visible .sleeve::before { transform: translateX(0.5rem); }
  @media (prefers-reduced-motion: reduce) { .sleeve::before { transition: none; } }
  .sleeve img { display: block; position: relative; box-sizing: border-box; width: 100%; height: auto; border: 1px solid var(--border); }
</style>
</head>
<body>
<main>
  <h1>Test reports</h1>
  <p class="muted">Vinyl Shop, full regression of commit ${link(`commit/${commit}`, `<code>${commit.slice(0, 7)}</code>`)}, <time datetime="${date.toISOString()}">${time}</time>${runId ? `, ${link(`actions/runs/${runId}`, 'pipeline run')}` : ''}</p>
  <ul class="reports" role="list">
${entries.join('\n')}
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
  const hasPyramid = Boolean(pyramid);
  const screenshots = await takeScreenshots(SITE, hasPyramid ? ['allure', 'pyramid'] : ['allure']);
  writeFileSync(`${SITE}/index.html`, toIndexPage({ ...run, hasPyramid, screenshots }));
  console.log(`Wrote ${SITE}/index.html`);
}
