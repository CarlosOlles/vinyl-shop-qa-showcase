# Task 60: Deploy every change and smoke test it

**Priority:** HIGH

[tag:phase-2] [tag:ci] [tag:api-tests] [tag:e2e] [tag:human] [tag:M]

**Description:** Second half of the pipeline (plan, section 5): after publishing the image, `deploy.yml` tells Render to run it, waits until that exact version is live, and runs the smoke tests against the public URL. A red run means that the deployment did not work, even if every test before the merge passed.

**Acceptance criteria:**
- [ ] After Task 58's job, the workflow calls Render's [deploy hook](https://render.com/docs/deploy-hooks) with the image of this commit, and fails if Render refuses it.
- [ ] It waits until `/actuator/info` returns this commit, with a limit and a message that says what was live when it gave up. The smoke tests never run against the old version.
- [ ] It runs `apiSmokeTest` and Playwright `@smoke` against the public URL, and uploads their reports when they fail.
- [ ] The hook address is a secret of the GitHub environment `production`, which only `main` can use. It never shows in a log.
- [ ] The run links to the shop, and the deployment is in the repository's "Deployments" list.

**Verification:**
- [ ] The waiting script has unit tests: right version, old version, app asleep or not answering, and time out.
- [ ] A run on `main` deploys and passes both smoke suites; its link and duration are in the card.
- [ ] A run with a commit that never goes live fails with a clear message (a unit test is enough if it cannot be done safely on the real service).

**Dependencies:** 57, 58, 59

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/deploy.yml`
- `.github/scripts/wait-for-version.mjs` and its test (new)
- `docs/test-strategy.md`, `docs/deployment.md`, `CLAUDE.md` (CI)

**Owner step (stop with `NEEDS-OWNER`):** copy the deploy hook from the settings of the service in Render and save it with `gh secret set RENDER_DEPLOY_HOOK_URL --env production`, pasting the value when it asks.

**Notes:**
- The deploy does not wait for `pr.yml` on `main`: a pull request must be up to date and green to merge, so the same code has already passed.
- The smoke tests write to the real database: each run leaves a few anonymous carts. They are small, and nobody else sees them.
- Do not hide a slow start with retries in the tests: the waiting step is the only place that waits.

**Estimated scope:** Medium
