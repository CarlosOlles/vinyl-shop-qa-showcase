/**
 * Unit tests for the screenshots of the report's entry page.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test allure/*.test.mjs`, run on
 *   every pull request).
 * - Risk covered: a decoration that stops the publication. The report matters most on the
 *   night when something is broken, and that can be the browser.
 * - Why this layer: a real browser does not fail on demand, and the pull request job that runs
 *   this has none. The nightly takes the real screenshots.
 * - Real / mocked: the script and the files are real. The browser is a small fake that writes
 *   the image or fails.
 */
import assert from 'node:assert/strict';
import { mkdtempSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, describe, it } from 'node:test';
import { fileFor, takeScreenshots } from './screenshots.mjs';

let site;
beforeEach(() => {
  site = mkdtempSync(join(tmpdir(), 'report-'));
});
afterEach(() => rmSync(site, { recursive: true, force: true }));

/** A browser that can fail on one of the pages, in one of the themes. */
function fakeBrowser({ failsOn, inTheme } = {}) {
  const browser = {
    closed: false,
    close: async () => {
      browser.closed = true;
    },
    newContext: async ({ colorScheme }) => ({
      setDefaultTimeout: () => {},
      route: async () => {},
      close: async () => {},
      newPage: async () => {
        let address;
        return {
          goto: async (url) => {
            address = url;
          },
          getByRole: () => ({
            first: () => ({ waitFor: async () => {}, evaluate: async () => {} }),
          }),
          screenshot: async ({ path }) => {
            if (address.includes(failsOn) && colorScheme === inTheme) {
              throw new Error('Timeout 15000ms exceeded.\nCall log:\n  - waiting');
            }
            writeFileSync(path, 'png');
          },
        };
      },
    }),
  };
  return browser;
}

describe('takeScreenshots', () => {
  let warnings;
  const warn = (message) => warnings.push(message);
  beforeEach(() => {
    warnings = [];
  });

  it('writes a light and a dark image of each page', async () => {
    const browser = fakeBrowser();

    const taken = await takeScreenshots(site, ['allure', 'pyramid'], {
      launch: async () => browser,
      warn,
    });

    assert.deepEqual(taken, ['allure', 'pyramid']);
    assert.deepEqual(readdirSync(join(site, 'screenshots')).sort(), [
      'allure-dark.png',
      'allure-light.png',
      'pyramid-dark.png',
      'pyramid-light.png',
    ]);
    assert.deepEqual(warnings, []);
    assert.ok(browser.closed);
  });

  // Playwright's message has several lines, and GitHub shows only the first of a warning.
  it('warns in one line and goes on when there is no browser', async () => {
    const launch = async () => {
      throw new Error("Executable doesn't exist at /chrome\nRun npx playwright install");
    };

    assert.deepEqual(await takeScreenshots(site, ['allure'], { launch, warn }), []);
    assert.equal(warnings.length, 1);
    assert.match(warnings[0], /Executable doesn't exist at \/chrome$/);
  });

  // The page shows the image of the visitor's theme, so half a pair is a broken image.
  it('drops both images of a page when one theme fails, and keeps the other page', async () => {
    const browser = fakeBrowser({ failsOn: 'allure', inTheme: 'dark' });

    const taken = await takeScreenshots(site, ['allure', 'pyramid'], {
      launch: async () => browser,
      warn,
    });

    assert.deepEqual(taken, ['pyramid']);
    assert.deepEqual(readdirSync(join(site, 'screenshots')).sort(), [
      'pyramid-dark.png',
      'pyramid-light.png',
    ]);
    assert.equal(warnings.length, 1);
    assert.match(warnings[0], /allure.*Timeout 15000ms exceeded\.$/);
    assert.ok(browser.closed);
  });
});

describe('fileFor', () => {
  beforeEach(() => {
    writeFileSync(join(site, 'index.html'), '');
    writeFileSync(join(site, 'a b.json'), '');
  });

  it('finds files and the index page of a folder, as GitHub Pages does', () => {
    assert.equal(fileFor(site, 'http://report.test/'), join(site, 'index.html'));
    assert.equal(fileFor(site, 'http://report.test/a%20b.json?x=1'), join(site, 'a b.json'));
  });

  it('finds nothing for a missing file or another site', () => {
    assert.equal(fileFor(site, 'http://report.test/none.json'), undefined);
    assert.equal(fileFor(site, 'https://example.com/index.html'), undefined);
  });
});
