/**
 * Unit tests for the Slack message about the nightly run.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test .github/scripts/*.test.mjs`).
 * - Risk covered: a message that says "passed" after a bad night, or no message at all.
 *   Also a webhook URL, which is a secret, printed in the public log of the run.
 * - Why this layer: a red or cancelled run is slow to produce for real, and a test must
 *   never post to the real channel.
 * - Real / mocked: the script, its process and the HTTP request are real. Slack is a local
 *   HTTP server that keeps what it receives. The test reports are short copies.
 */
import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, describe, it } from 'node:test';
import { fileURLToPath } from 'node:url';
import { buildMessage, formatDuration } from './slack-message.mjs';

const RUN = {
  jobs: { frontend: 'success', mutation: 'success' },
  branch: 'main',
  sha: '0123456789abcdef0123456789abcdef01234567',
  repositoryUrl: 'https://github.com/owner/shop',
  runUrl: 'https://github.com/owner/shop/actions/runs/1',
  reportUrl: 'https://github.com/owner/shop/actions/runs/1#artifacts',
  duration: '12 min 5 s',
  layers: [],
};

const layer = (name, statuses, emptyReports = []) => ({
  name,
  tests: statuses.map((status) => ({ suite: 'S', name: 'n', status })),
  emptyReports,
});

const bodyOf = (message) => message.blocks.map((block) => block.text.text).join('\n');

describe('buildMessage', () => {
  it('reports a green run with branch, commit, duration and links', () => {
    const message = buildMessage(RUN);

    assert.equal(message.text, '✅ Nightly regression passed on main');
    const body = bodyOf(message);
    assert.match(body, /✅ Nightly regression passed/);
    assert.match(body, /main/);
    assert.ok(body.includes(`<${RUN.repositoryUrl}/commit/${RUN.sha}|0123456>`));
    assert.ok(body.includes('12 min 5 s'));
    assert.ok(body.includes(`<${RUN.reportUrl}|Report>`));
    assert.ok(body.includes(`<${RUN.runUrl}|Run>`));
  });

  it('shows run, passed, failed, flaky and skipped for each layer', () => {
    const body = bodyOf(
      buildMessage({
        ...RUN,
        layers: [
          layer('Integration', ['passed', 'passed']),
          layer('UI E2E', ['passed', 'passed', 'passed', 'failed', 'failed', 'flaky', 'skipped']),
        ],
      }),
    );

    assert.match(body, /Layer +Run +Passed +Failed +Flaky +Skipped/);
    assert.match(body, /Integration +2 +2 +0 +0 +0\n/);
    assert.match(body, /UI E2E +6 +3 +2 +1 +1\n/);
  });

  // Mutation testing is in no layer: without the job name the table would look all green.
  it('names the jobs that failed or did not run', () => {
    const message = buildMessage({
      ...RUN,
      jobs: { frontend: 'success', mutation: 'failure', 'test-summary': 'skipped' },
    });

    assert.equal(message.text, '❌ Nightly regression failed on main');
    assert.match(bodyOf(message), /mutation: failure, test-summary: skipped/);
    assert.doesNotMatch(bodyOf(message), /frontend: success/);
  });

  it('reports a cancelled run as cancelled, unless a job also failed', () => {
    const cancelled = buildMessage({ ...RUN, jobs: { e2e: 'cancelled', frontend: 'success' } });
    const failed = buildMessage({ ...RUN, jobs: { e2e: 'cancelled', frontend: 'failure' } });

    assert.equal(cancelled.text, '❌ Nightly regression cancelled on main');
    assert.equal(failed.text, '❌ Nightly regression failed on main');
  });

  it('tells a layer without results from one where nothing failed', () => {
    const body = bodyOf(
      buildMessage({
        ...RUN,
        layers: [layer('API E2E', [], ['a']), layer('Contract', ['passed'], ['b'])],
      }),
    );

    assert.match(body, /API E2E +no results\n/);
    assert.match(body, /Contract +1 +1 +0 +0 +0 +incomplete\n/);
  });

  it('says so when the results could not be read', () => {
    assert.match(bodyOf(buildMessage({ ...RUN, layers: undefined })), /could not be read/);
  });

  // Git allows these characters in a branch name. Unescaped, <!channel> notifies everyone.
  it('does not let a branch name become a mention or a link', () => {
    const message = buildMessage({ ...RUN, branch: 'fix/<!channel>&co' });

    assert.ok(bodyOf(message).includes('fix/&lt;!channel&gt;&amp;co'));
    assert.ok(message.text.includes('fix/&lt;!channel&gt;&amp;co'));
    assert.ok(message.blocks.every((block) => block.text.verbatim === true));
  });
});

describe('formatDuration', () => {
  it('counts from the start of the run', () => {
    const now = new Date('2026-12-23T02:10:05Z');

    assert.equal(formatDuration('2026-12-23T02:09:20Z', now), '45 s');
    assert.equal(formatDuration('2026-12-23T01:58:00Z', now), '12 min 5 s');
    assert.equal(formatDuration('2026-12-23T01:07:05Z', now), '1 h 3 min');
  });

  // The start time comes from the GitHub API. If that call fails, the message still goes out.
  it('is unknown without a start time', () => {
    assert.equal(formatDuration('', new Date()), 'unknown');
    assert.equal(formatDuration(undefined, new Date()), 'unknown');
  });
});

describe('the command', () => {
  let root;
  let slack;
  let received;
  let answer;
  let unanswered;
  let webhookUrl;

  beforeEach(async () => {
    root = mkdtempSync(join(tmpdir(), 'slack-message-'));
    received = [];
    answer = { status: 200, body: 'ok' };
    // What to do with the first requests instead of answering them, one function for each.
    unanswered = [];
    slack = createServer(async (request, response) => {
      let body = '';
      for await (const chunk of request) body += chunk;
      received.push({ method: request.method, type: request.headers['content-type'], body });
      const leaveUnanswered = unanswered.shift();
      if (leaveUnanswered) return leaveUnanswered(request);
      // For an answer that breaks the rules of HTTP, which response would not send.
      if (answer.raw) return request.socket.end(answer.raw);
      response.writeHead(answer.status, answer.headers).end(answer.body);
    });
    slack.listen(0, '127.0.0.1');
    await once(slack, 'listening');
    webhookUrl = `http://127.0.0.1:${slack.address().port}/services/FAKE-PATH`;
  });

  afterEach(async () => {
    slack.closeAllConnections();
    if (slack.listening) await new Promise((resolve) => slack.close(resolve));
    rmSync(root, { recursive: true, force: true });
  });

  // Not spawnSync: it would block the fake server, which runs in this process.
  async function run(env = {}) {
    const script = fileURLToPath(new URL('./slack-message.mjs', import.meta.url));
    const child = spawn(process.execPath, [script], {
      cwd: root,
      env: {
        ...process.env,
        SLACK_WEBHOOK_URL: webhookUrl,
        NEEDS: JSON.stringify({ frontend: { result: 'failure', outputs: {} } }),
        BRANCH: 'main',
        COMMIT_SHA: RUN.sha,
        REPOSITORY_URL: RUN.repositoryUrl,
        RUN_URL: RUN.runUrl,
        REPORT_URL: RUN.reportUrl,
        RUN_STARTED_AT: '2026-12-23T01:07:05Z',
        SLACK_RETRY_DELAY_MS: '10',
        ...env,
      },
    });
    let output = '';
    child.stdout.on('data', (chunk) => (output += chunk));
    child.stderr.on('data', (chunk) => (output += chunk));
    const [status] = await once(child, 'close');
    return { status, output };
  }

  function writeReport(content) {
    const folder = join(root, 'app/build/test-results/frontendTest');
    mkdirSync(folder, { recursive: true });
    writeFileSync(join(folder, 'junit.xml'), content);
  }

  it('posts the message with the results of the reports on disk', async () => {
    writeReport('<testsuite><testcase name="a" classname="A"/></testsuite>');

    const { status, output } = await run();

    assert.equal(status, 0, output);
    assert.equal(received.length, 1);
    assert.equal(received[0].method, 'POST');
    assert.match(received[0].type, /^application\/json/);
    const message = JSON.parse(received[0].body);
    assert.equal(message.text, '❌ Nightly regression failed on main');
    assert.match(bodyOf(message), /Unit \(frontend\) +1 +1 +0 +0 +0\n/);
    assert.match(bodyOf(message), /UI E2E +no results\n/);
  });

  it('posts nothing and passes without the secret', async () => {
    for (const missing of ['', ' \n']) {
      const { status, output } = await run({ SLACK_WEBHOOK_URL: missing });

      assert.equal(status, 0, output);
      assert.match(output, /SLACK_WEBHOOK_URL is not set/);
    }
    assert.equal(received.length, 0);
  });

  // A job killed halfway can leave a truncated report. That night needs the message most.
  it('still posts when a report is broken', async () => {
    mkdirSync(join(root, 'e2e/test-results'), { recursive: true });
    writeFileSync(join(root, 'e2e/test-results/results.json'), '{"suites": [');

    const { status, output } = await run();

    assert.equal(status, 0, output);
    assert.match(bodyOf(JSON.parse(received[0].body)), /could not be read/);
  });

  const hang = () => {};
  const hangUp = (request) => request.socket.destroy();

  // The nightly of 27 December 2026 was red only because Slack was slow once (Task 105).
  for (const [reason, leaveUnanswered] of [
    ['a timeout', hang],
    ['a network error', hangUp],
  ]) {
    it(`tries again after ${reason}, and the log keeps the first failure`, async () => {
      unanswered = [leaveUnanswered];

      const { status, output } = await run({ SLACK_TIMEOUT_MS: '1000' });

      assert.equal(status, 0, output);
      assert.equal(received.length, 2);
      assert.equal(received[1].body, received[0].body);
      assert.match(output, /the request failed \(\w+\).*[Tt]rying once more/);
      assert.match(output, /Posted to Slack/);
      assert.ok(!output.includes('FAKE-PATH'), output);
    });
  }

  // A message that is lost without a red job would look like a night without a nightly.
  it('fails when the second try gets no answer either, without a third one', async () => {
    unanswered = [hang, hang];

    const { status, output } = await run({ SLACK_TIMEOUT_MS: '1000' });

    assert.equal(status, 1, output);
    assert.equal(received.length, 2);
    assert.match(output, /not posted to Slack: the request failed \(TimeoutError\)/);
    assert.ok(!output.includes('FAKE-PATH'), output);
  });

  // An error code is an answer: the same request would only get it again.
  it('fails with the reason, and without a second try, when Slack rejects the message', async () => {
    answer = { status: 404, body: 'no_service' };

    const { status, output } = await run();

    assert.equal(status, 1);
    assert.equal(received.length, 1);
    assert.match(output, /404 no_service/);
    assert.ok(!output.includes('FAKE-PATH'), output);
  });

  // Following it would send the message to a server nobody chose. The body of a redirect
  // often repeats the address, which has the secret part of the webhook.
  it('does not follow a redirect, and prints only its status', async () => {
    const location = 'https://other.test/services/FAKE-PATH';
    answer = { status: 307, headers: { location }, body: `Redirecting to ${location}` };

    const { status, output } = await run();

    assert.equal(status, 1);
    assert.equal(received.length, 1);
    assert.match(output, /it answered 307\s*$/);
    assert.ok(!output.includes('FAKE-PATH'), output);
  });

  // What a proxy or a web framework answers for an address it does not know.
  it('does not print the body of an error that repeats the address', async () => {
    answer = { status: 404, body: 'Cannot POST /services/FAKE-PATH' };

    const { status, output } = await run();

    assert.equal(status, 1);
    assert.match(output, /it answered 404\s*$/);
    assert.ok(!output.includes('FAKE-PATH'), output);
  });

  // The error of fetch then has the raw bytes of the answer, and Node prints all of an
  // error that nobody catches. ZZ is not a chunk size.
  it('prints only the status when the body of an error cannot be read', async () => {
    answer = {
      raw: [
        'HTTP/1.1 404 Not Found',
        'Transfer-Encoding: chunked',
        '',
        'ZZ https://other.test/services/FAKE-PATH',
        '',
      ].join('\r\n'),
    };

    const { status, output } = await run();

    assert.equal(status, 1);
    assert.equal(received.length, 1);
    for (const part of ['other.test', 'services', 'FAKE-PATH']) {
      assert.ok(!output.includes(part), output);
    }
    assert.match(output, /it answered 404\s*$/);
  });

  // Node puts the URL in the error message of an invalid one.
  it('never prints the webhook URL', async () => {
    slack.closeAllConnections();
    await new Promise((resolve) => slack.close(resolve));

    for (const url of [webhookUrl, 'hooks.slack.test/services/FAKE-PATH']) {
      const { status, output } = await run({ SLACK_WEBHOOK_URL: url });

      assert.equal(status, 1);
      assert.match(output, /Slack/);
      assert.ok(!output.includes('FAKE-PATH'), output);
    }
  });
});
