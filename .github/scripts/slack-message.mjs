/**
 * Posts the result of the nightly run to Slack, through an Incoming Webhook (decision D5).
 *
 *   node .github/scripts/slack-message.mjs
 *
 * Reads the test reports in the current folder with the functions of test-summary.mjs, so
 * Slack and the summary page show the same numbers. Everything else comes from the
 * environment; the notify-slack job of nightly.yml sets it. Without SLACK_WEBHOOK_URL (a
 * fork, or a repository where the owner has not created it) it posts nothing and exits 0.
 *
 * The webhook URL is a secret: whoever has it can post to the channel. That is why no
 * error below prints the URL, or an error of fetch, which can contain it.
 *
 * https://docs.slack.dev/messaging/sending-messages-using-incoming-webhooks/
 */
import { setTimeout as wait } from 'node:timers/promises';
import { fileURLToPath } from 'node:url';
import { countResults, NIGHTLY_LAYERS, readLayers } from './test-summary.mjs';

/**
 * Slack reads <...> as links and mentions, so <!channel> in a branch name would notify
 * everyone. https://docs.slack.dev/messaging/formatting-message-text/
 */
const escapeSlack = (text) =>
  text.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');

/** From the start of the run until now: when this runs, every other job has finished. */
export function formatDuration(startedAt, now) {
  const seconds = Math.round((now - Date.parse(startedAt)) / 1000);
  if (Number.isNaN(seconds)) return 'unknown';
  const minutes = Math.floor(seconds / 60);
  if (minutes === 0) return `${seconds} s`;
  if (minutes < 60) return `${minutes} min ${seconds % 60} s`;
  return `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
}

/** Slack has no simple table, so this one is aligned with spaces in a code block. */
function toTable(layers) {
  const header = ['Layer', 'Run', 'Passed', 'Failed', 'Flaky', 'Skipped'];
  const width = Math.max(...[header[0], ...layers.map(({ name }) => name)].map((s) => s.length));
  const toLine = ([name, ...cells]) =>
    [name.padEnd(width), ...cells.map((cell, i) => String(cell).padStart(header[i + 1].length))].join(
      '  ',
    );
  const rows = layers.map((layer) => {
    // Zeros would look like a layer where nothing failed.
    if (layer.tests.length === 0) return `${layer.name.padEnd(width)}  no results`;
    const { run, passed, failed, flaky, skipped } = countResults(layer);
    const line = toLine([layer.name, run, passed, failed, flaky, skipped]);
    return layer.emptyReports.length > 0 ? `${line}  incomplete` : line;
  });
  return ['```', toLine(header), ...rows, '```'].join('\n');
}

/**
 * The body of the request. `jobs` maps each job of the run to its result. They decide
 * between ✅ and ❌, not the tests: mutation testing and the coverage gates can fail the
 * night with every test green. `layers` is undefined when the reports could not be read.
 */
export function buildMessage({
  jobs,
  branch,
  sha,
  repositoryUrl,
  runUrl,
  reportUrl,
  duration,
  layers,
}) {
  // A job that was skipped did not do its part of the regression either.
  const unsuccessful = Object.entries(jobs).filter(([, result]) => result !== 'success');
  const cancelled = unsuccessful.some(([, result]) => result === 'cancelled');
  const failed = unsuccessful.some(([, result]) => result === 'failure');
  let title = '✅ Nightly regression passed';
  if (unsuccessful.length > 0) {
    title = `❌ Nightly regression ${cancelled && !failed ? 'cancelled' : 'failed'}`;
  }

  const sections = [
    `*${title}*`,
    `Branch: ${escapeSlack(branch)}  |  Commit: <${repositoryUrl}/commit/${sha}|${sha.slice(0, 7)}>  |  Duration: ${duration}`,
    ...(unsuccessful.length > 0
      ? [`Jobs: ${unsuccessful.map(([job, result]) => `${job}: ${result}`).join(', ')}`]
      : []),
    layers ? toTable(layers) : 'The test results could not be read. The log of the run says why.',
    `<${reportUrl}|Report>  |  <${runUrl}|Run>`,
  ];
  return {
    // What the notification on a phone or desktop shows; the blocks are the message itself.
    text: `${title} on ${escapeSlack(branch)}`,
    blocks: sections.map((text) => ({
      type: 'section',
      // verbatim: no automatic links or mentions, such as @here in a branch name.
      text: { type: 'mrkdwn', text, verbatim: true },
    })),
  };
}

// Only the unit tests set these two variables, so that they do not wait for the real times.
const TIMEOUT_MS = Number(process.env.SLACK_TIMEOUT_MS ?? 10_000);
const RETRY_DELAY_MS = Number(process.env.SLACK_RETRY_DELAY_MS ?? 5_000);

/**
 * Returns what went wrong, or undefined. Never the URL, see the top of the file.
 *
 * A request without an answer is tried once more: on 27 December 2026 Slack was slow for a
 * moment, and a nightly with every test green was red (Task 105). The known cost: if Slack
 * got the first message but did not answer in time, the message arrives twice.
 */
async function post(webhookUrl, message, triesLeft = 2) {
  let response;
  try {
    response = await fetch(webhookUrl, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(message),
      // Not followed. With 'error' it would look like a request without an answer.
      redirect: 'manual',
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
  } catch (error) {
    const problem = `the request failed (${error.cause?.code ?? error.name})`;
    if (triesLeft === 1) return problem;
    console.error(`No answer from Slack: ${problem}. Trying once more.`);
    await wait(RETRY_DELAY_MS);
    return post(webhookUrl, message, triesLeft - 1);
  }
  // Slack answers with a short code, such as no_service for a webhook that was deleted. It
  // is not tried again: the same request would get the same answer. Any other body, such as
  // the one of a redirect or of a proxy, is left out because it can repeat the URL.
  if (!response.ok) {
    // Without the catch, Node would print the error of a broken body, which can have the URL.
    const code = (await response.text().catch(() => '')).trim();
    return `it answered ${response.status}${/^[a-z_]{1,50}$/.test(code) ? ` ${code}` : ''}`;
  }
}

function readResults() {
  try {
    return readLayers(process.cwd(), NIGHTLY_LAYERS);
  } catch (error) {
    // A job that was killed can leave half a report. The message matters more that night.
    console.error(`The test results could not be read: ${error.message}`);
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const { env } = process;
  const webhookUrl = env.SLACK_WEBHOOK_URL?.trim();
  if (webhookUrl) {
    const needs = Object.entries(JSON.parse(env.NEEDS));
    const problem = await post(
      webhookUrl,
      buildMessage({
        jobs: Object.fromEntries(needs.map(([job, { result }]) => [job, result])),
        branch: env.BRANCH,
        sha: env.COMMIT_SHA,
        repositoryUrl: env.REPOSITORY_URL,
        runUrl: env.RUN_URL,
        reportUrl: env.REPORT_URL,
        duration: formatDuration(env.RUN_STARTED_AT, new Date()),
        layers: readResults(),
      }),
    );
    if (problem) {
      console.error(`The message was not posted to Slack: ${problem}`);
      process.exitCode = 1;
    } else {
      console.log('Posted to Slack.');
    }
  } else {
    console.log('SLACK_WEBHOOK_URL is not set: nothing was posted to Slack.');
  }
}
