# Task 58: Publish the app image from main

**Priority:** HIGH

[tag:phase-2] [tag:ci] [tag:human] [tag:M]

**Description:** First half of the deployment pipeline: every change of the app on `main` becomes a container image in the GitHub Container Registry (GHCR), tagged with its commit. Render then runs that image instead of building its own, so the build happens once, and going back to an earlier version means choosing an earlier tag. The decision is recorded in an ADR.

**Acceptance criteria:**
- [ ] `deploy.yml` runs on every push to `main` that changes something inside the image (app, frontend, Gradle build, `Dockerfile`), and by hand. A change of documents or cards starts nothing.
- [ ] It builds the jar and the image as `pr.yml` does (`JAR_SOURCE=prebuilt`), gives it the commit of Task 57, and pushes it to `ghcr.io` with the full commit SHA as its tag, plus `latest`.
- [ ] It uses only the `GITHUB_TOKEN`, and only the publishing job can write packages. Two runs never overlap, and a running one is not cancelled.
- [ ] ADR 0009 explains why Render runs a published image, with the alternatives: Render building from Git, and "After CI Checks Pass".
- [ ] The owner has made the package public, so Render and anyone else can pull it without a token.

**Verification:**
- [ ] `actionlint` passes in `pipeline-checks`.
- [ ] A run on `main` publishes the image, and `docker pull` works without signing in.
- [ ] The published image starts against an empty PostgreSQL 18, and `/actuator/info` returns its commit.
- [ ] A push that changes only a card starts no run.

**Dependencies:** C6, 57

**Parent:** None

**Children:** None

**Files likely touched:**
- `.github/workflows/deploy.yml` (new)
- `docs/adr/0009-*.md` (new), `docs/adr/README.md`
- `CLAUDE.md` (CI)

**Owner step (stop with `NEEDS-OWNER`):** a new package is [private at first](https://docs.github.com/en/packages/learn-github-packages/configuring-a-packages-access-control-and-visibility). After the first run: GitHub profile, "Packages", the package, "Package settings", "Change visibility", "Public". A public package can never be made private again.

**Note:** `workflow_dispatch` works only once the file is on `main`. To try it before the merge, use a temporary `push` trigger on the branch, as Task 35 did, and remove it.

**Estimated scope:** Medium
