/**
 * Takes the screenshots of the report's entry page: the first screen of each subpage, in the
 * light and the dark theme, as files of the report that has just been built.
 *
 * They are only a preview. Whatever goes wrong here ends in a warning, and the entry page
 * keeps its text links.
 */
import { existsSync, mkdirSync, rmSync, statSync } from 'node:fs';
import { createRequire } from 'node:module';
import { join } from 'node:path';

/** The size of the images, which toIndexPage() writes in the page. */
export const VIEWPORT = { width: 1000, height: 750 };

const THEMES = ['light', 'dark'];

/** Not a real address (.test is reserved): the browser gets every file from the disk. */
const ORIGIN = 'http://report.test';

/** The file of the site behind an address, or nothing when it is missing or on another site. */
export function fileFor(site, address) {
  const { origin, pathname } = new URL(address);
  if (origin !== ORIGIN) return undefined;
  const path = join(site, decodeURIComponent(pathname));
  const file = existsSync(path) && statSync(path).isDirectory() ? join(path, 'index.html') : path;
  return existsSync(file) ? file : undefined;
}

/**
 * The Playwright of the UI tests, so that there is one version of it and one browser to
 * install. Loaded here and not with an import: the report also has to build without it.
 */
async function launchChromium() {
  const { chromium } = createRequire(new URL('../e2e/package.json', import.meta.url))(
    '@playwright/test',
  );
  return chromium.launch();
}

async function takeScreenshot(browser, { site, name, theme }) {
  const context = await browser.newContext({
    baseURL: ORIGIN,
    colorScheme: theme,
    viewport: VIEWPORT,
    // Allure shows the time in the zone of the browser, and the entry page in UTC.
    timezoneId: 'UTC',
  });
  try {
    context.setDefaultTimeout(15_000);
    // Allure loads its data with fetch, which browsers refuse on file://. This does the work
    // of a web server, and also keeps the report from calling any other site.
    // https://playwright.dev/docs/api/class-route#route-fulfill
    await context.route('**/*', (route) => {
      const path = fileFor(site, route.request().url());
      return path ? route.fulfill({ path }) : route.fulfill({ status: 404 });
    });
    const page = await context.newPage();
    // Playwright advises against networkidle in tests, which should wait for what they check.
    // Here nothing is checked, and it does not depend on the texts of Allure's page. The
    // heading is there to not take a picture of an empty page.
    await page.goto(`${ORIGIN}/${name}/`, { waitUntil: 'networkidle' });
    const title = page.getByRole('heading').first();
    await title.waitFor();
    // When a test failed, Allure opens its layer and scrolls down to it, and the result of the
    // run is out of view. 'end' is as far up as the title allows, in whatever element scrolls.
    await title.evaluate((node) => node.scrollIntoView({ block: 'end', behavior: 'instant' }));
    await page.screenshot({
      path: join(site, imagePath(name, theme)),
      animations: 'disabled',
    });
  } finally {
    await context.close();
  }
}

/** Where the image of a subpage is, seen from the entry page. */
export const imagePath = (name, theme) => `screenshots/${name}-${theme}.png`;

/** Returns the names of the subpages that have their two images. */
export async function takeScreenshots(
  site,
  names,
  // The ::warning:: makes GitHub show it on the page of the run.
  { launch = launchChromium, warn = (message) => console.log(`::warning::${message}`) } = {},
) {
  // Playwright explains its errors in many lines, and a warning has only one.
  const firstLine = (error) => String(error.message).split('\n')[0];
  const taken = [];
  let browser;
  try {
    browser = await launch();
    mkdirSync(join(site, 'screenshots'), { recursive: true });
    for (const name of names) {
      try {
        for (const theme of THEMES) await takeScreenshot(browser, { site, name, theme });
        taken.push(name);
      } catch (error) {
        // Both images or none: the page shows the one of the visitor's theme.
        for (const theme of THEMES) rmSync(join(site, imagePath(name, theme)), { force: true });
        warn(`No screenshot of ${name} in the entry page: ${firstLine(error)}`);
      }
    }
  } catch (error) {
    warn(`No screenshots in the entry page: ${firstLine(error)}`);
  } finally {
    // The images are already on the disk, so a browser that fails to close changes nothing.
    await browser?.close().catch(() => {});
  }
  return taken;
}
