# Task 37: Slack notifications

**Priority:** LOW

[tag:phase-1] [tag:reporting] [tag:human] [tag:S]

**Description:** Nightly result posted to a real Slack workspace through an Incoming Webhook stored as a GitHub secret (decision D5).

**Acceptance criteria:**
- [ ] Owner creates the workspace/webhook and stores it as `SLACK_WEBHOOK_URL` (never committed).
- [ ] Message: ✅/❌, branch and commit, per-layer run/passed/failed/flaky/skipped (from the summary data of Task 35), duration, links to the report and the run.
- [ ] Notification step runs on success and failure; skipped cleanly if the secret is missing.

**Verification:**
- [ ] A manual nightly run posts the message to Slack.

**Dependencies:** 35

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/nightly.yml`
- `.github/scripts/slack-message.*`

**Estimated scope:** Small
