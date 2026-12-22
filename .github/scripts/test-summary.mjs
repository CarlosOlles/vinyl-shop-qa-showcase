/**
 * One table with the results of every test layer, for the summary page of a pipeline run.
 *
 *   node .github/scripts/test-summary.mjs
 *
 * Reads the reports the test commands left in the repository, so it also works locally
 * after a build. Exits with 1 when a test failed, when a test was skipped (rule F1 in
 * CONSTRAINTS.md: none of the test tools fails on that by itself) or when one of the
 * suites below left no results. A suite that silently ran nothing looks as green as one
 * that passed, and the other suites of its layer would hide it: after a renamed @Tag,
 * for example, Gradle runs 0 tests, writes no report and still succeeds.
 *
 * The functions are exported so the nightly pipeline (Task 35), Slack (Task 37) and the
 * pyramid page (Task 43) read the reports in the same way. No dependencies on purpose:
 * the script runs before, or without, any `npm ci`.
 */
import { appendFileSync, existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

/**
 * A test that starts Spring belongs to the integration layer, whatever its name or
 * package. Only a real annotation counts, at the start of a line, not one in a comment.
 */
const SPRING_TEST = /^@(SpringBootTest|WebMvcTest|DataJpaTest)\b/m;

/**
 * The layers of docs/test-strategy.md, cheapest first, and where their reports are.
 * Gradle runs the unit and integration tests in one task, hence `spring`: which of the
 * two kinds in the reports belongs to the layer. Every report is mandatory.
 */
const LAYERS = [
  { name: 'Unit (frontend)', reports: ['app/build/test-results/frontendTest'] },
  {
    name: 'Unit (backend)',
    reports: ['app/build/test-results/test', 'app/build/test-results/openApiDiff'],
    spring: false,
  },
  { name: 'Integration', reports: ['app/build/test-results/test'], spring: true },
  {
    name: 'Contract',
    reports: [
      'app/build/test-results/pactConsumerTest',
      'app/build/test-results/contractTest',
      'app/build/test-results/openApiExport',
    ],
  },
  {
    // The pull request runs both tasks, the second one only in part. A pipeline that
    // runs apiRegressionTest alone (it includes the smoke tests) needs its own list.
    name: 'API E2E',
    reports: ['api-tests/build/test-results/apiSmokeTest', 'api-tests/build/test-results/apiRegressionTest'],
  },
  { name: 'UI E2E', reports: ['e2e/test-results/results.json'] },
];

const JAVA_TEST_SOURCES = ['app/src/test/java', 'app/src/openApiDiff/java'];

const ENTITIES = { lt: '<', gt: '>', quot: '"', apos: "'", amp: '&' };

function unescapeXml(text) {
  return text.replace(/&(?:(lt|gt|quot|apos|amp)|#(\d+)|#x([\da-f]+));/gi, (_, name, decimal, hex) =>
    name ? ENTITIES[name] : String.fromCodePoint(decimal ? Number(decimal) : parseInt(hex, 16)),
  );
}

/** Reads a JUnit XML report, the format Gradle and Vitest write. */
export function parseJunit(xml) {
  // Console output is the only place where text could look like a <testcase>: everywhere
  // else XML requires `<` to be escaped. That is why a pattern is enough here.
  const results = xml.replace(/<!\[CDATA\[.*?\]\]>/gs, '');
  const testcase = /<testcase\b((?:"[^"]*"|'[^']*'|[^>"'])*?)(?:\/>|>(.*?)<\/testcase>)/gs;
  return [...results.matchAll(testcase)].map(([, attributes, content = '']) => {
    const attribute = (name) =>
      unescapeXml(new RegExp(`\\s${name}="([^"]*)"`).exec(attributes)?.[1] ?? '');
    let status = 'passed';
    if (/<(failure|error)\b/.test(content)) status = 'failed';
    else if (/<skipped\b/.test(content)) status = 'skipped';
    return { suite: attribute('classname'), name: attribute('name'), status };
  });
}

/** Playwright's own outcomes. Its JUnit report would not tell a flaky test from a passed one. */
const PLAYWRIGHT_STATUS = {
  expected: 'passed',
  unexpected: 'failed',
  flaky: 'flaky',
  skipped: 'skipped',
};

/** Reads the report of Playwright's `json` reporter. */
export function parsePlaywright({ suites = [] }) {
  return suites.flatMap((suite) => [
    ...(suite.specs ?? []).flatMap((spec) =>
      spec.tests.map((test) => {
        const status = PLAYWRIGHT_STATUS[test.status];
        if (!status) throw new Error(`Unknown Playwright status "${test.status}" in ${spec.file}`);
        return { suite: spec.file, name: spec.title, status };
      }),
    ),
    ...parsePlaywright(suite),
  ]);
}

function readReports(path) {
  if (!existsSync(path)) return [];
  if (path.endsWith('.json')) return parsePlaywright(JSON.parse(readFileSync(path, 'utf8')));
  return readdirSync(path)
    .filter((file) => file.endsWith('.xml'))
    .flatMap((file) => parseJunit(readFileSync(join(path, file), 'utf8')));
}

function startsSpring(root, className) {
  // A @Nested class is reported as Outer$Inner and lives in Outer.java.
  const file = `${className.replace(/\$.*/, '').replaceAll('.', '/')}.java`;
  const source = JAVA_TEST_SOURCES.map((folder) => join(root, folder, file)).find(existsSync);
  if (!source) throw new Error(`No source file for the test class ${className}`);
  return SPRING_TEST.test(readFileSync(source, 'utf8'));
}

/** Every layer with its tests, and those of its reports that are missing or have none. */
export function readLayers(root) {
  return LAYERS.map(({ name, reports, spring }) => {
    const suites = reports.map((path) => ({
      path,
      tests: readReports(join(root, path)).filter(
        (test) => spring === undefined || startsSpring(root, test.suite) === spring,
      ),
    }));
    return {
      name,
      tests: suites.flatMap((suite) => suite.tests),
      emptyReports: suites.filter((suite) => suite.tests.length === 0).map((suite) => suite.path),
    };
  });
}

const describeTest = (layer, test) => `${layer.name}: ${test.status}: ${test.suite}: ${test.name}`;
const describeEmptyReports = (layer) =>
  layer.emptyReports.map((path) => `${layer.name}: no test results in ${path}`);

/** What must fail the pipeline. A flaky test passed on retry: it is listed, not rejected. */
export function findProblems(layers) {
  return layers.flatMap((layer) => [
    ...describeEmptyReports(layer),
    ...layer.tests
      .filter((test) => test.status === 'failed' || test.status === 'skipped')
      .map((test) => describeTest(layer, test)),
  ]);
}

export function toMarkdown(layers) {
  const rows = layers.map(({ name, tests }) => {
    const count = (status) => tests.filter((test) => test.status === status).length;
    const run = tests.length - count('skipped');
    return `| ${name} | ${run} | ${count('passed')} | ${count('failed')} | ${count('flaky')} | ${count('skipped')} |`;
  });
  const attention = layers
    .flatMap((layer) => [
      ...describeEmptyReports(layer),
      ...layer.tests
        .filter((test) => test.status !== 'passed')
        .map((test) => describeTest(layer, test)),
    ])
    // Test names are free text: keep each on its line and out of the page's markup.
    .map((line) => `- ${line.replace(/\s+/g, ' ').replaceAll('`', "'").replaceAll('<', '&lt;')}`);
  return [
    '## Tests per layer',
    '',
    '| Layer | Run | Passed | Failed | Flaky | Skipped |',
    '|---|---:|---:|---:|---:|---:|',
    ...rows,
    ...(attention.length > 0 ? ['', ...attention] : []),
    '',
  ].join('\n');
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const layers = readLayers(process.cwd());
  const markdown = toMarkdown(layers);
  console.log(markdown);
  // The file GitHub shows on the page of the run; not set on a developer's machine.
  if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, markdown);

  const problems = findProblems(layers);
  for (const problem of problems) console.error(problem);
  if (problems.length > 0) process.exitCode = 1;
}
