/**
 * Unit tests for the test pyramid page.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test .github/scripts/*.test.mjs`).
 * - Risk covered: a page that shows a pyramid the repository does not have. A test counted
 *   in the wrong layer, or in none, is not visible on the page itself.
 * - Why this layer: counting and writing HTML is pure logic. In a pipeline the numbers
 *   change with every pull request, so nothing there could say which ones are right.
 * - Real / mocked: the script, the parser it shares with test-summary and the file system
 *   are real. The reports and test sources are short copies of what the repository has.
 */
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { afterEach, beforeEach, describe, it } from 'node:test';
import { readPyramid, toHtml } from './test-pyramid-report.mjs';

let root;
const write = (path, content) => {
  mkdirSync(dirname(join(root, path)), { recursive: true });
  writeFileSync(join(root, path), content);
};
const cases = (classname, ...contents) =>
  `<testsuite>${contents
    .map((content, i) => `<testcase name="case ${i}" classname="${classname}">${content}</testcase>`)
    .join('')}</testsuite>`;
const layer = (name) => readPyramid(root).find((candidate) => candidate.name === name);

/** A class of :app with one plain test, and its report. */
const appTest = (name, annotation = '') => {
  write(`app/src/test/java/shop/${name}.java`, `${annotation}\nclass ${name} {\n  @Test\n  void a() {}\n}`);
  write(`app/build/test-results/test/TEST-${name}.xml`, cases(`shop.${name}`, ''));
};

/** Every suite of the nightly with one test, so that each case below changes one thing. */
beforeEach(() => {
  root = mkdtempSync(join(tmpdir(), 'test-pyramid-'));
  appTest('CartTest');
  appTest('ControllerTest', '@WebMvcTest(CartController.class)');
  appTest('RepositoryTest', '@DataJpaTest');
  appTest('ServiceTest', '@SpringBootTest');
  write('app/src/openApiDiff/java/shop/DiffTest.java', 'class DiffTest {\n  @Test\n  void a() {}\n}');
  write('app/build/test-results/openApiDiff/a.xml', cases('shop.DiffTest', ''));
  write('app/src/test/java/shop/PactTest.java', '@SpringBootTest\nclass PactTest {\n  @TestTemplate\n  void a() {}\n}');
  write('app/build/test-results/contractTest/a.xml', cases('shop.PactTest', '', ''));
  write('app/src/test/java/shop/ExportTest.java', '@SpringBootTest\nclass ExportTest {\n  @Test\n  void a() {}\n}');
  write('app/build/test-results/openApiExport/a.xml', cases('shop.ExportTest', ''));
  write('api-tests/src/test/java/shop/ApiTest.java', 'class ApiTest {\n  @Test\n  void a() {}\n}');
  write('api-tests/build/test-results/apiRegressionTest/a.xml', cases('shop.ApiTest', ''));
  write('frontend/src/cart.test.ts', "it('adds', () => {});");
  write('app/build/test-results/frontendTest/a.xml', cases('src/cart.test.ts', ''));
  write('frontend/src/cart.pact.test.ts', "it('reads', () => {});");
  write('app/build/test-results/pactConsumerTest/a.xml', cases('src/cart.pact.test.ts', ''));
  write(
    'e2e/test-results/results.json',
    JSON.stringify({ suites: [{ specs: [{ title: 'buys', file: 'a.ts', tests: [{ status: 'expected' }] }] }] }),
  );
});
afterEach(() => rmSync(root, { recursive: true }));

describe('the layer of a test', () => {
  it('comes from the suite it runs in and, in :app, from its Spring annotation', () => {
    assert.deepEqual(
      readPyramid(root).map(({ tier, name, tests }) => [tier, name, tests]),
      [
        ['UI E2E', 'UI E2E', 1],
        ['API E2E', 'API E2E', 1],
        ['Contract', 'Contract', 3],
        ['Service integration', 'Service integration', 1],
        ['Integration slices', 'Integration slice, data', 1],
        ['Integration slices', 'Integration slice, web', 1],
        ['Unit', 'Unit, backend', 2],
        ['Unit', 'Unit, frontend', 1],
      ],
    );
  });

  // Without this, a new kind of Spring test would be counted as a unit test.
  for (const [reason, source] of [
    ['a slice without a layer', '@JsonTest\nclass NewTest {'],
    ['an annotation of our own', '@IntegrationTest\nclass NewTest {'],
    ['a Spring context of its own', 'import org.springframework.test.context.ContextConfiguration;\nclass NewTest {'],
    ['a container without Spring', 'import org.testcontainers.containers.GenericContainer;\nclass NewTest {'],
    ['a base class that may start Spring', 'class NewTest extends BaseTest {'],
    ['two layers at once', '@WebMvcTest\n@SpringBootTest\nclass NewTest {'],
  ]) {
    it(`is refused for ${reason}`, () => {
      write('app/src/test/java/shop/NewTest.java', `${source}\n  @Test\n  void a() {}\n}`);
      write('app/build/test-results/test/TEST-NewTest.xml', cases('shop.NewTest', ''));

      assert.throws(() => readPyramid(root), /shop\.NewTest/);
    });
  }

  it('is refused for a suite that belongs to no layer', () => {
    write('app/build/test-results/performanceTest/a.xml', cases('shop.CartTest', ''));

    assert.throws(() => readPyramid(root), /app\/build\/test-results\/performanceTest/);
  });

  // It is there after a local PR-style run. Its tests are in apiRegressionTest too.
  it('ignores the API smoke run instead of counting its tests twice', () => {
    write('api-tests/build/test-results/apiSmokeTest/a.xml', cases('shop.ApiTest', ''));

    assert.equal(layer('API E2E').tests, 1);
  });
});

describe('the numbers of a layer', () => {
  it('count a parameterised JUnit test once, and each of its cases', () => {
    write(
      'app/src/test/java/shop/CartTest.java',
      `/** Not a test: @Test. */
class CartTest {
  @Nested
  class Adding {
    @Test
    void a() {}
    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {0, 1, 2})
    void b(int quantity) {}
  }
}`,
    );
    write('app/build/test-results/test/TEST-CartTest.xml', cases('shop.CartTest$Adding', '', '', '', ''));

    const { tests, run } = layer('Unit, backend');
    assert.deepEqual({ tests, run }, { tests: 3, run: 5 }); // DiffTest adds one of each
  });

  it('count a Vitest it.each once, and each of its cases', () => {
    write(
      'frontend/src/cart.test.ts',
      "describe('cart', () => {\n  it('a', () => {});\n  it.each([1, 2])('b %s', () => {});\n  it.each<[string]>([['x']])('c', () => {});\n});",
    );
    write('app/build/test-results/frontendTest/a.xml', cases('src/cart.test.ts', '', '', '', ''));

    const { tests, run } = layer('Unit, frontend');
    assert.deepEqual({ tests, run }, { tests: 3, run: 4 });
  });

  it('count a Playwright test once, and each browser it ran in', () => {
    const spec = { title: 'buys', file: 'a.ts', tests: [{ status: 'expected' }, { status: 'flaky' }] };
    write('e2e/test-results/results.json', JSON.stringify({ suites: [{ suites: [{ specs: [spec] }] }] }));

    const { tests, run, passed, flaky } = layer('UI E2E');
    assert.deepEqual({ tests, run, passed, flaky }, { tests: 1, run: 2, passed: 1, flaky: 1 });
  });

  it('show failed and skipped tests; a skipped test counts as a test that did not run', () => {
    write('app/src/test/java/shop/CartTest.java', 'class CartTest {\n  @Test\n  void a() {}\n  @Test\n  void b() {}\n  @Test\n  void c() {}\n}');
    write(
      'app/build/test-results/test/TEST-CartTest.xml',
      cases('shop.CartTest', '', '<failure/>', '<skipped/>'),
    );

    const { tests, run, passed, failed, skipped } = layer('Unit, backend');
    assert.deepEqual({ tests, run, passed, failed, skipped }, { tests: 4, run: 3, passed: 2, failed: 1, skipped: 1 });
  });

  it('are zero for a layer without tests, which stays in the pyramid', () => {
    rmSync(join(root, 'e2e/test-results'), { recursive: true });

    const { tests, run, complete } = layer('UI E2E');
    assert.deepEqual({ tests, run, complete }, { tests: 0, run: 0, complete: false });
  });

  // A way of writing tests the script does not know must not lower the count in silence.
  it('are refused when the source does not explain the cases that ran', () => {
    write('frontend/src/cart.test.ts', "scenario('adds', () => {});");

    assert.throws(() => readPyramid(root), /src\/cart\.test\.ts/);
  });

  it('are refused when nothing failed but the source has more tests than cases ran', () => {
    write('frontend/src/cart.test.ts', "it('a', () => {});\nit('b', () => {});");

    assert.throws(() => readPyramid(root), /src\/cart\.test\.ts ran 1 cases, but 2 tests/);
  });

  // An import that fails: Vitest reports one failed case, named after the file.
  it('keep a Vitest file that failed before its tests started', () => {
    write('frontend/src/cart.test.ts', "it('a', () => {});\nit('b', () => {});");
    write(
      'app/build/test-results/frontendTest/a.xml',
      '<testsuite><testcase classname="src/cart.test.ts" name="src/cart.test.ts"><failure/></testcase></testsuite>',
    );

    const { tests, run, failed } = layer('Unit, frontend');
    assert.deepEqual({ tests, run, failed }, { tests: 2, run: 1, failed: 1 });
  });

  // An exception in @BeforeAll: Gradle reports one failed case for the whole class.
  it('keep a JUnit class that failed before its tests started', () => {
    write('app/src/test/java/shop/CartTest.java', 'class CartTest {\n  @Test\n  void a() {}\n  @Test\n  void b() {}\n}');
    write(
      'app/build/test-results/test/TEST-CartTest.xml',
      '<testsuite><testcase name="initializationError" classname="shop.CartTest"><failure/></testcase></testsuite>',
    );

    const { tests, run, failed } = layer('Unit, backend');
    assert.deepEqual({ tests, run, failed }, { tests: 3, run: 2, failed: 1 }); // DiffTest adds one of each
  });

  // Each has a report of its own, but the tests of both are in one source file.
  it('count two @Nested classes of one file once each', () => {
    const nested = (name) => `  @Nested\n  class ${name} {\n    @Test\n    void a() {}\n  }\n`;
    write('app/src/test/java/shop/CartTest.java', `class CartTest {\n${nested('Adding')}${nested('Total')}}`);
    write('app/build/test-results/test/TEST-CartTest.xml', cases('shop.CartTest$Adding', ''));
    write('app/build/test-results/test/TEST-Total.xml', cases('shop.CartTest$Total', ''));

    const { tests, run } = layer('Unit, backend');
    assert.deepEqual({ tests, run }, { tests: 3, run: 3 }); // DiffTest adds one of each
  });

  it('are marked incomplete when one of the suites of the layer is missing', () => {
    rmSync(join(root, 'app/build/test-results/contractTest'), { recursive: true });

    const { tests, complete } = layer('Contract');
    assert.deepEqual({ tests, complete }, { tests: 2, complete: false });
  });
});

describe('toHtml', () => {
  const run = { commit: 'abcdef1234567890', date: new Date('2026-12-23T01:07:00Z') };
  const layers = () => readPyramid(root);

  it('shows tests and cases per layer, the commit and the date', () => {
    const html = toHtml(layers(), run);

    assert.match(html, /3 tests, 4 cases/); // Contract
    assert.match(html, /abcdef1/);
    assert.match(html, /<time datetime="2026-12-23T01:07:00\.000Z">23 December 2026, 01:07 UTC<\/time>/);
    assert.match(html, /All 12 cases passed/);
  });

  it('draws the bars in proportion to the tests of the tier', () => {
    const html = toHtml(layers(), run);

    assert.deepEqual(
      [...html.matchAll(/style="width: ([\d.]+)%"/g)].map(([, width]) => Number(width)),
      [33.3, 33.3, 100, 33.3, 66.7, 100],
    );
  });

  // The page is opened from a downloaded artifact, without a network or its neighbours.
  it('loads nothing from outside the file', () => {
    const html = toHtml(layers(), { ...run, repository: 'https://github.com/o/r', runId: '7' });

    assert.doesNotMatch(html, /<(script|link|img|iframe)\b|@import|url\(/);
    assert.match(html, /href="https:\/\/github\.com\/o\/r\/commit\/abcdef1234567890"/);
    assert.match(html, /href="https:\/\/github\.com\/o\/r\/actions\/runs\/7"/);
  });

  // The page is also an artifact of its own, where that link would lead nowhere.
  it('links to the Allure report only when it is next to it', () => {
    assert.match(toHtml(layers(), { ...run, allure: '../allure/' }), /<a href="\.\.\/allure\/">/);
    assert.doesNotMatch(toHtml(layers(), run), /Allure/);
  });

  it('says in words what failed, was skipped or left no results', () => {
    write('app/build/test-results/test/TEST-CartTest.xml', cases('shop.CartTest', '<failure/>'));
    write('api-tests/build/test-results/apiRegressionTest/a.xml', cases('shop.ApiTest', '<skipped/>'));
    rmSync(join(root, 'e2e/test-results'), { recursive: true });
    const html = toHtml(layers(), run);

    assert.match(html, /1 failed, 1 skipped/);
    // Highlighted in the row of its layer and in the total, for each of the two.
    assert.equal(html.match(/<td class="attention">1<\/td>/g)?.length, 4);
    assert.match(html, /No complete results from: UI E2E/);
    assert.doesNotMatch(html, /cases passed/);
  });

  it('draws a pyramid without tests', () => {
    const empty = layers().map((l) => ({ ...l, tests: 0, run: 0, passed: 0, complete: false }));

    assert.doesNotMatch(toHtml(empty, run), /NaN|Infinity|cases passed/);
  });
});

describe('the command', () => {
  const script = fileURLToPath(new URL('./test-pyramid-report.mjs', import.meta.url));
  const page = () => join(root, 'build/test-pyramid/index.html');
  const execute = () =>
    spawnSync(process.execPath, [script], {
      cwd: root,
      encoding: 'utf8',
      env: { ...process.env, GITHUB_SHA: 'abcdef1234567890', GITHUB_REPOSITORY: '', GITHUB_RUN_ID: '' },
    });

  it('writes the page, without the path of the machine', () => {
    const { status, stderr } = execute();

    assert.equal(stderr, '');
    assert.equal(status, 0);
    assert.ok(!readFileSync(page(), 'utf8').includes(root));
  });

  // Failed tests are the business of test-summary. The page has to show them.
  it('succeeds after a failed test', () => {
    write('app/build/test-results/test/TEST-CartTest.xml', cases('shop.CartTest', '<failure/>'));

    assert.equal(execute().status, 0);
  });

  it('writes the page, with the failure, when a whole file failed before its tests started', () => {
    write('frontend/src/cart.test.ts', "it('a', () => {});\nit('b', () => {});");
    write('app/build/test-results/frontendTest/a.xml', cases('src/cart.test.ts', '<failure/>'));

    assert.equal(execute().status, 0);
    assert.match(readFileSync(page(), 'utf8'), /1 failed/);
  });

  it('fails and writes no page when a test has no layer', () => {
    appTest('NewTest', '@JsonTest');

    const { status, stderr } = execute();

    assert.equal(status, 1);
    assert.match(stderr, /shop\.NewTest/);
    assert.ok(!existsSync(page()));
  });
});
