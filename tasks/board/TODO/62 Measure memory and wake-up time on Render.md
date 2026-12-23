# Task 62: Measure memory and wake-up time on Render

**Priority:** MEDIUM

[tag:phase-2] [tag:backend] [tag:infra] [tag:S]

**Description:** The memory settings of the image were chosen without the real server, and `app/README.md` leaves their tuning to this phase. Measure the app on Render's free plan and change only what the numbers justify.

**Acceptance criteria:**
- [ ] `app/README.md` has the memory in use and the wake-up time measured on Render, with the date and the method: at least three wake-ups from sleep, and the memory after the smoke tests.
- [ ] If the app is killed for memory or takes much longer to wake up than the minute Render announces, a setting changes, and it is measured again. Otherwise nothing changes, and the document says so.
- [ ] The Compose stack keeps the same settings and the same 512 MB limit.

**Verification:**
- [ ] The numbers can be repeated with the steps in the document.
- [ ] If a setting changed: `pr-gate` and the deploy are green with it.

**Dependencies:** 60

**Parent:** None

**Children:** None

**Files likely touched:**
- `app/README.md`
- `Dockerfile` (only if a setting changes)

**Note:** the memory is read in the Render dashboard, so the owner may have to send the figure. Sleep takes 15 minutes without traffic: leave the shop alone and measure later, never keep a session waiting for it.

**Estimated scope:** Small
