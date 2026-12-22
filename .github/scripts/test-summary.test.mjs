/**
 * Unit tests for the per-layer test summary of the pipelines.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test .github/scripts/*.test.mjs`).
 * - Risk covered: a summary that miscounts. A skipped test it does not see, or a layer
 *   that ran nothing, would let the pipeline pass without the tests everybody relies on
 *   (CONSTRAINTS.md, F1).
 * - Why this layer: reading reports is pure logic. A pipeline run could only show it by
 *   breaking a real test each time.
 * - Real / mocked: the script and the file system are real. The reports are short copies
 *   of what Gradle, Vitest and Playwright write.
 */
import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { afterEach, beforeEach, describe, it } from 'node:test';
import { findProblems, parseJunit, parsePlaywright, readLayers, toMarkdown } from './test-summary.mjs';

const statuses = (tests) => tests.map((test) => test.status);

describe('parseJunit', () => {
  it('reads passed, failed, errored and skipped test cases', () => {
    const tests = parseJunit(`<?xml version="1.0" encoding="UTF-8"?>
      <testsuite name="shop.CartTest" tests="5" skipped="1" failures="1" errors="1">
        <testcase name="adds()" classname="shop.CartTest" time="0.1"/>
        <testcase name="totals()" classname="shop.CartTest" time="0.1">
        </testcase>
        <testcase name="fails()" classname="shop.CartTest"><failure message="no">at x</failure></testcase>
        <testcase name="breaks()" classname="shop.CartTest"><error message="no"/></testcase>
        <testcase name="waits()" classname="shop.CartTest"><skipped/></testcase>
      </testsuite>`);

    assert.deepEqual(statuses(tests), ['passed', 'passed', 'failed', 'failed', 'skipped']);
    assert.deepEqual(tests[0], { suite: 'shop.CartTest', name: 'adds()', status: 'passed' });
  });

  it('reads the names Vitest escapes', () => {
    const [test] = parseJunit(
      '<testsuites><testsuite><testcase classname="src/a.test.ts" name="cart &gt; says &quot;1 &amp; 2&quot;"></testcase></testsuite></testsuites>',
    );

    assert.equal(test.name, 'cart > says "1 & 2"');
  });

  // A test may print XML, or a stack trace that contains it. That is not a result.
  it('ignores what the tests printed', () => {
    const tests = parseJunit(`<testsuite>
        <testcase name="a" classname="A"/>
        <system-out><![CDATA[<testcase name="b" classname="B"><skipped/></testcase>]]></system-out>
      </testsuite>`);

    assert.deepEqual(statuses(tests), ['passed']);
  });

  // `>` is legal inside an attribute, so the tag does not end at the first one.
  it('reads a name with an unescaped ">"', () => {
    const tests = parseJunit('<testsuite><testcase name="a -> b" classname="A"><skipped/></testcase></testsuite>');

    assert.deepEqual(tests, [{ suite: 'A', name: 'a -> b', status: 'skipped' }]);
  });
});

describe('parsePlaywright', () => {
  it('reads nested suites and tells a flaky test from a passed one', () => {
    const spec = (title, status) => ({ title, file: 'cart.spec.ts', tests: [{ status }] });
    const tests = parsePlaywright({
      suites: [
        {
          title: 'cart.spec.ts',
          specs: [spec('adds', 'expected')],
          suites: [
            { title: 'errors', specs: [spec('a', 'unexpected'), spec('b', 'flaky'), spec('c', 'skipped')] },
          ],
        },
      ],
    });

    assert.deepEqual(statuses(tests), ['passed', 'failed', 'flaky', 'skipped']);
    assert.deepEqual(tests[1], { suite: 'cart.spec.ts', name: 'a', status: 'failed' });
  });

  it('refuses a status it does not know instead of dropping the test', () => {
    const report = { suites: [{ specs: [{ title: 'a', file: 'a.ts', tests: [{ status: 'new' }] }] }] };

    assert.throws(() => parsePlaywright(report), /new/);
  });
});

describe('readLayers', () => {
  let root;
  const write = (path, content) => {
    mkdirSync(dirname(join(root, path)), { recursive: true });
    writeFileSync(join(root, path), content);
  };
  const report = (classname, inside = '') =>
    `<testsuite><testcase name="t" classname="${classname}">${inside}</testcase></testsuite>`;
  const layer = (name) => readLayers(root).find((candidate) => candidate.name === name);

  beforeEach(() => {
    root = mkdtempSync(join(tmpdir(), 'test-summary-'));
  });
  afterEach(() => rmSync(root, { recursive: true }));

  it('separates unit and integration tests of the same Gradle task by the Spring annotation', () => {
    write('app/src/test/java/shop/CartTest.java', '/** Unlike a @SpringBootTest. */\nclass CartTest {}');
    write('app/src/test/java/shop/RepositoryTest.java', '@DataJpaTest\nclass RepositoryTest {}');
    // A @Nested class has its own report and no source file of its own.
    write('app/build/test-results/test/TEST-1.xml', report('shop.CartTest$Adding'));
    write('app/build/test-results/test/TEST-2.xml', report('shop.RepositoryTest'));

    assert.deepEqual(layer('Unit (backend)').tests.map((test) => test.suite), ['shop.CartTest$Adding']);
    assert.deepEqual(layer('Integration').tests.map((test) => test.suite), ['shop.RepositoryTest']);
  });

  it('adds up the reports of every suite of a layer', () => {
    write('app/build/test-results/pactConsumerTest/vitest-junit.xml', report('src/a.pact.test.ts'));
    write('app/build/test-results/contractTest/TEST-1.xml', report('shop.Pact'));

    assert.equal(layer('Contract').tests.length, 2);
  });

  it('reads the Playwright report', () => {
    write(
      'e2e/test-results/results.json',
      JSON.stringify({ suites: [{ specs: [{ title: 'buys', file: 'a.ts', tests: [{ status: 'expected' }] }] }] }),
    );

    assert.equal(layer('UI E2E').tests.length, 1);
  });

  it('keeps a layer without reports, with no tests', () => {
    assert.deepEqual(layer('API E2E').tests, []);
  });
});

describe('findProblems', () => {
  const layers = (...tests) => [{ name: 'Contract', tests }];
  const test = (status) => ({ suite: 'A', name: 'a', status });

  it('accepts passed tests', () => {
    assert.deepEqual(findProblems(layers(test('passed'))), []);
  });

  it('rejects a skipped test and names it', () => {
    assert.deepEqual(findProblems(layers(test('passed'), test('skipped'))), ['Contract: skipped: A: a']);
  });

  it('rejects a failed test', () => {
    assert.deepEqual(findProblems(layers(test('failed'))), ['Contract: failed: A: a']);
  });

  it('rejects a layer that ran no tests', () => {
    assert.deepEqual(findProblems(layers()), ['Contract: no test results']);
  });

  // It passed on retry: reported and fixed under its own issue (CONSTRAINTS.md, "Flaky tests").
  it('does not reject a flaky test', () => {
    assert.deepEqual(findProblems(layers(test('flaky'))), []);
  });
});

describe('toMarkdown', () => {
  it('writes one row per layer with every count', () => {
    const tests = ['passed', 'passed', 'failed', 'flaky', 'skipped'].map((status, i) => ({
      suite: 'A',
      name: `t${i}`,
      status,
    }));
    const markdown = toMarkdown([{ name: 'UI E2E', tests }]);

    assert.match(markdown, /\| Layer \| Run \| Passed \| Failed \| Flaky \| Skipped \|/);
    // Skipped tests did not run.
    assert.match(markdown, /\| UI E2E \| 4 \| 2 \| 1 \| 1 \| 1 \|/);
  });

  it('lists the tests that need attention, on one line each', () => {
    const markdown = toMarkdown([
      { name: 'UI E2E', tests: [{ suite: 'a.ts', name: 'has `ticks`\nand <b>', status: 'flaky' }] },
    ]);

    assert.match(markdown, /^- UI E2E: flaky: a\.ts: has 'ticks' and &lt;b>$/m);
  });
});
