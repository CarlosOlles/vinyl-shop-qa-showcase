/**
 * Unit tests for the script that prepares and assembles the public test report.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test allure/*.test.mjs`, run on
 *   every pull request).
 * - Risk covered: the report is public. A path, a machine name or a trace that slips into it
 *   cannot be taken back. And a test under the wrong layer would tell the wrong story.
 * - Why this layer: it is pure logic on small JSON files. A real nightly has no failed test
 *   to show what a failure would publish.
 * - Real / mocked: the script is real and Allure itself is not started. The results are short
 *   copies of what the four Allure adapters write.
 */
import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { attachmentFiles, prepareResult, removeAnalytics, toIndexPage } from './build-report.mjs';

const CONTEXT = {
  root: '/home/runner/work/shop/shop',
  home: '/home/runner',
  javaLayers: new Map([['shop.CartTest', 'Unit (backend)']]),
};
const label = (name, value) => ({ name, value });
const layerOf = (result) =>
  prepareResult(result, CONTEXT)
    .labels.filter(({ name }) => name === 'layer')
    .map(({ value }) => value);

describe('prepareResult: layer', () => {
  it('gives a Java test the layer that its class has in the test summary', () => {
    const labels = [label('framework', 'junit-platform'), label('testClass', 'shop.CartTest')];

    assert.deepEqual(layerOf({ labels }), ['Unit (backend)']);
  });

  it('tells the Pact consumer tests from the unit tests of the frontend', () => {
    const labels = [label('framework', 'vitest')];

    assert.deepEqual(layerOf({ labels, fullName: 'fe:src/api/cart.test.ts#adds' }), [
      'Unit (frontend)',
    ]);
    assert.deepEqual(layerOf({ labels, fullName: 'fe:src/api/cart.pact.test.ts#adds' }), [
      'Contract',
    ]);
  });

  it('knows the Playwright tests', () => {
    assert.deepEqual(layerOf({ labels: [label('framework', 'playwright')] }), ['UI E2E']);
  });

  // A class without a JUnit report. Its tests must stay in the report, where they are seen.
  it('keeps a test whose layer is unknown and says so', () => {
    const labels = [label('framework', 'junit-platform'), label('testClass', 'shop.NewTest')];

    assert.deepEqual(layerOf({ labels }), ['Unknown layer']);
  });
});

describe('prepareResult: nothing private', () => {
  it('removes the labels that name the machine', () => {
    const labels = [
      label('framework', 'playwright'),
      label('host', 'my-laptop'),
      label('thread', '12@my-laptop.main'),
    ];

    assert.doesNotMatch(JSON.stringify(prepareResult({ labels }, CONTEXT)), /my-laptop/);
  });

  it('shortens the paths of the repository and the home folder at any depth', () => {
    const { statusDetails, steps } = prepareResult(
      {
        labels: [label('framework', 'playwright')],
        statusDetails: {
          trace: 'at file:///home/runner/work/shop/shop/e2e/a.ts:1\nat /home/runner/.npm/x.js:2',
        },
        steps: [{ name: 'open', steps: [{ name: 'read /home/runner/work/shop/shop/e2e/b.ts' }] }],
      },
      CONTEXT,
    );

    assert.equal(statusDetails.trace, 'at e2e/a.ts:1\nat ~/.npm/x.js:2');
    assert.equal(steps[0].steps[0].name, 'read e2e/b.ts');
  });

  // A report built on a developer's machine: there the user name is in every path.
  it('shortens Windows paths, with either slash', () => {
    const context = { ...CONTEXT, root: 'C:\\Users\\ana\\shop', home: 'C:\\Users\\ana' };
    const { name } = prepareResult(
      {
        labels: [],
        name: 'file:///C:/Users/ana/shop/a.ts C:\\Users\\ana\\shop\\b.ts C:\\Users\\ana\\c',
      },
      context,
    );

    assert.equal(name, 'a.ts b.ts ~\\c');
  });

  // A trace holds every request, header and path of the test, in a file nobody reviews.
  it('keeps screenshots and videos and drops every other attachment', () => {
    const video = { name: 'video', type: 'video/webm', source: 'v.webm' };
    const screenshot = { name: 'shot', type: 'image/png', source: 's.png' };
    const result = prepareResult(
      {
        labels: [label('framework', 'playwright')],
        attachments: [video, { name: 'trace', type: 'application/zip', source: 't.zip' }],
        steps: [
          {
            name: 'step',
            attachments: [screenshot, { name: 'page', type: 'text/markdown', source: 'e.md' }],
          },
        ],
      },
      CONTEXT,
    );

    assert.deepEqual(result.attachments, [video]);
    assert.deepEqual(result.steps[0].attachments, [screenshot]);
    assert.deepEqual(attachmentFiles(result), ['v.webm', 's.png']);
  });
});

// The adapter records each attempt of vi.waitFor as a step, so a test that passed would
// show failed steps.
it('prepareResult drops the steps of the Vitest tests', () => {
  const labels = [label('framework', 'vitest')];
  const result = { labels, fullName: 'fe:src/a.test.ts#a', steps: [{ status: 'failed' }] };

  assert.deepEqual(prepareResult(result, CONTEXT).steps, []);
});

describe('removeAnalytics', () => {
  const page = `<body><div id="app"></div>
    <script async src="https://www.googletagmanager.com/gtag/js?id=G-1"></script>
    <script>
        window.dataLayer = window.dataLayer || [];
        gtag('config', 'G-1', {});
    </script>
    <script src="app.js"></script></body>`;

  it('removes the Google Analytics scripts and keeps the others', () => {
    const cleaned = removeAnalytics(page);

    assert.doesNotMatch(cleaned, /googletagmanager|gtag|dataLayer/);
    assert.match(cleaned, /<script src="app\.js"><\/script>/);
  });

  // After an update of Allure the scripts may look different. Better no report than one
  // that tracks its visitors.
  it('refuses a page where a part of it is left', () => {
    assert.throws(
      () => removeAnalytics('<link href="https://www.googletagmanager.com/x">'),
      /Google Analytics/,
    );
  });
});

describe('toIndexPage', () => {
  const run = {
    commit: 'abcdef1234567',
    date: new Date('2026-12-23T01:07:00Z'),
    repository: 'https://github.com/owner/shop',
    runId: '42',
    hasPyramid: true,
    screenshots: ['allure', 'pyramid'],
  };
  const linkTo = (html, page) =>
    html.match(new RegExp(`<a href="${page}/">(?:(?!</a>)[^])*</a>`))?.[0] ?? '';

  it('names the commit, the date and the pipeline run', () => {
    const html = toIndexPage(run);

    assert.match(html, /href="https:\/\/github\.com\/owner\/shop\/commit\/abcdef1234567"/);
    assert.match(html, /2026-12-23 01:07 UTC/);
    assert.match(html, /href="https:\/\/github\.com\/owner\/shop\/actions\/runs\/42"/);
  });

  it('shows each report with its name and its screenshot in one link', () => {
    const html = toIndexPage(run);

    for (const [page, name] of [
      ['allure', 'Allure report'],
      ['pyramid', 'Test pyramid'],
    ]) {
      const link = linkTo(html, page);
      assert.ok(link.includes(name), `${name} is in the link`);
      assert.ok(link.includes(`src="screenshots/${page}-light.png"`));
      assert.ok(link.includes(`srcset="screenshots/${page}-dark.png"`));
    }
  });

  // Without the size the text jumps when the image arrives.
  it('gives every image an alternative text and its size', () => {
    const images = toIndexPage(run).match(/<img\b[^>]*>/g) ?? [];

    assert.equal(images.length, 2);
    for (const image of images) {
      assert.match(image, / alt="[^"]+"/);
      assert.match(image, / width="\d+" height="\d+"/);
    }
  });

  // A local build without a browser, or a browser that failed in the nightly.
  it('keeps the links without the screenshots', () => {
    const html = toIndexPage({ ...run, screenshots: [] });

    assert.match(linkTo(html, 'allure'), /Allure report/);
    assert.match(linkTo(html, 'pyramid'), /Test pyramid/);
    assert.doesNotMatch(html, /<img|<source|screenshots\//);
  });

  it('leaves out only the screenshot that is missing', () => {
    const html = toIndexPage({ ...run, screenshots: ['pyramid'] });

    assert.doesNotMatch(linkTo(html, 'allure'), /<img/);
    assert.match(linkTo(html, 'pyramid'), /<img/);
  });

  // There is no pyramid page when a test belongs to no layer.
  it('says that the pyramid is missing instead of linking to nothing', () => {
    const html = toIndexPage({ ...run, hasPyramid: false, screenshots: ['allure'] });

    assert.match(html, /Test pyramid/);
    assert.match(html, /not available for this run/);
    assert.doesNotMatch(html, /pyramid\/|pyramid-(light|dark)/);
    assert.match(linkTo(html, 'allure'), /<img/);
  });

  it('has no script and loads nothing from another site', () => {
    const html = toIndexPage(run);

    assert.doesNotMatch(html, /<script|<link|@import|url\(/);
    assert.doesNotMatch(html, /(?:src|srcset)="(?:https?:)?\/\//);
  });
});
