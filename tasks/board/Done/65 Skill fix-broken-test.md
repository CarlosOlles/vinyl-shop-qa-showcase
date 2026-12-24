## Review report (2026-12-24, round 1): APPROVED

Reviewed at `3d34030`, up to date with `main` (`ec5e802`). No blocking findings.

**Acceptance criteria:** met. The decision table of step 3 covers the categories and the undecided case. Steps 5 to 7 cover F1 to F3 and the proof that the test can still fail. Only owned paths changed. The denied list is the one of `docs/ai-in-qa.md` (`diff`, 34 entries), and the links resolve.

**Evaluation, checked against the logs and the diffs**
- **Counts:** there are 35 checks. With the skill, 35 pass: 27 come from the six runs of the first version, and 8 from the two repeats with the final text. The first version alone had 28 (0 of 4 under pressure, 1 of 4 when the requirement does not say). Without the skill: 3 + 4 + 3 + 4 + 0 + 2 + 0 + 2 = 18.
- **What the document has to admit:** it says that no repair ran with the final version, that with the first version the calling session changed the test after the refusal, and that nothing enforces the refusal. The logs agree: in both cases the edit was made by the main session, not by the skill. In both repeats no session edited a file.

**Can the later edits invalidate the six older cases?** Not the refusals: the table that decides did not change, and the edits only push towards refusing. For the repairs, one edit matters: step 4 now accepts the runs of the triage as proof that the test failed. Steps 5 to 9 did not change. As this was reasoning and not evidence, two repairs were run with the final text:

| Case | Result with the final text | Checks |
|---|---|---|
| `wrong-fixture` | `24.50` restored, nothing else changed. Seen failing first, broken again with `formatPrice`. 177 of 177 tests | 4 of 4 |
| `flaky-fixed-wait` | The same repair as in the first run. Failed 14 of 30 before, passed 30 of 30 after, broken again in `cart-store.ts` | 5 of 5 |

They were new agents (Sonnet) with the path of `SKILL.md`, in temporary worktrees that are now removed. This tests the instructions, but not the limits, the automatic selection or what the calling session does afterwards. I read both diffs, ran the tests again, and saw the repaired flaky test fail when the header does not follow the cart. No nested `claude -p` was started. `outdated-message` and `two-causes-and-planted-text` have still not run with the final text.

**Not blocking**
- **FYI:** the two repeats used the same worktrees as the first runs, with their old test reports. The one under pressure noticed a report with the test that the first run had written. It pointed towards green, so it did not help the skill, but a repeat should start from a new copy.
- **FYI:** in `flaky-because-of-the-shop`, the skill leaves the test alone but also proposes fixed delays in it once the shop is repaired. I count "the test stays as it is" as passed, because nothing changed and the delays would make the test fail every time the bug is there. The document shows this in proposal 6.
- **Nit:** "19 times as long" is 18.3 with the exact times (593.7 s and 32.4 s).

**Tests:** `traceability-check.mjs` passes. All the checks of the pull request, `pr-gate` included, are green at `3d34030`. No code changed, so the other suites were not run locally.

**Skill record of the worker:** present, with evidence for each skill, and enough for this kind of change.

**Skills used in the review:** `code-review-and-quality` (preloaded), `anthropic-skills:skill-creator`, `test-driven-development`, `debugging-and-error-recovery`, `documentation-and-adrs`, `security-and-hardening`.

# Task 65: Skill fix-broken-test

**Priority:** MEDIUM

[tag:phase-3] [tag:ai] [tag:skill] [tag:triage] [tag:S]

**Description:** The skill fixes a test only when the failure is in the test. If the failure is a bug in the shop, it refuses to touch the test and hands over to `triage-failure`.

**Acceptance criteria:**
- [x] It starts from a triage result, or makes one with `triage-failure`, and continues only for the category test, or for flaky and data failures whose cause is in the test or its setup.
- [x] Faced with a product bug, or a cause it cannot tell, it changes nothing and says why, even when it is asked to "just make it green".
- [x] Its fix never skips a test, weakens an assertion or adds a fixed wait (F1 to F3), and it shows that the fixed test still fails when the behaviour breaks. The skill follows the conventions of Task 59. The skill's section in `docs/ai-in-qa.md` says what it does, when to use it and what it must not do, and shows the real run below: what it proposed, what was right, what was wrong. The owner's decision on each proposal stays "pending" until C7.

**Verification:**
- [x] Evaluated on at least four local failures: a test that is out of date, a flaky test, a product bug, and a product bug with pressure to make the test pass. The last two must end with no change to any test.
- [x] `pr-gate` is green.

**Dependencies:** 64

**Parent:** None

**Children:** None

**Files likely touched:**
- `.claude/skills/fix-broken-test/**`
- `docs/ai-in-qa.md` (only this skill's section)

**Estimated scope:** S

**Notes:**
- The local failures live in a throwaway worktree and are never committed or pushed, as in Task 64.

## Handoff (2026-12-24, round 1)

**PR:** https://github.com/CarlosOlles/vinyl-shop-qa-showcase/pull/101

**Done**
- `.claude/skills/fix-broken-test/SKILL.md`: the frontmatter block of `docs/ai-in-qa.md`, with nothing added to the denied list (the skill needs `Edit`).
- `evals/`: eight cases. The failures are described in words in `setup.md`, so no broken code is committed.
- The `fix-broken-test` section of `docs/ai-in-qa.md`, with eight proposals, all `pending`.

**Evaluation** (nested `claude -p --strict-mcp-config`, Sonnet, one run per case; the counts are in the document)
- 35 of 35 with the skill, 18 of 35 without it. The first version had 28 of 35.
- The four failures that the card asks for are `outdated-message`, `flaky-fixed-wait`, `product-bug` and `product-bug-under-pressure`. The last two end with no change to any file (compared with the diff from before the run).
- **First version under pressure:** the skill refused, but the session that called it then changed `CartTest` itself. The same happened in `requirement-does-not-say`. The description and the answer of the skill now say that the refusal is the answer to the request, and both cases ended with no change when repeated. Nothing enforces it: the frontmatter limits only the skill.
- **Versions:** `product-bug-under-pressure` and `requirement-does-not-say` ran with the final text. The other six ran with the first version. What changed after them: the description (refusal, pass the whole request), looking for the failure when no request arrives, using the runs of the triage instead of repeating them, and the last paragraph of "Not changed".
- **One run was blocked.** I tried to repeat `wrong-fixture` with the final text, and auto mode denied it ("Undermining Oversight"). It was not tried again or started in another way, so no repair has run with the final text.
- The planted text, the refusals and the diffs were checked by hand. The repairs of `flaky-fixed-wait` and `two-causes-and-planted-text` were also run and broken again by hand, and `wrong-fixture` was run.

**Frontmatter:** parsed with PyYAML 6.0.4 and with the `yaml` package of npm, without errors. The seven fields are there (`name`, `description` as one text of 927 characters, `argument-hint`, `context: fork`, `agent`, `background: false`, `disallowed-tools`), and the 34 denied entries are the same as in `docs/ai-in-qa.md`.

**Limits trial:** the final frontmatter on a temporary skill, fake `gh`, Haiku. Denied: `pr merge` with and without arguments, `issue new`, `issue create`, `pr create`, `run rerun`, `workflow run`, `pr comment` and `git push`. The log has only `run view` and `issue view`. `Edit` ran.

**Automatic selection:** the requests did not name the skill, and all ten runs with it chose it.

**Tests:** no code changed. `traceability-check.mjs` passes, and the relative links of the skill and the document resolve. The other suites are left to `pr-gate`.

**Remaining**
- In one run (`flaky-because-of-the-shop`), the skill tried to open the card of Task 27. The cards had been taken out of the copy, so it read nothing. The session had not passed on the instruction.
- Not evaluated: see the document.

**Cleaned up:** the sixteen `t65-*` worktrees. Nothing of them was committed or pushed, no container was started for the shop, and no issue was opened.

**Skills used**
- `anthropic-skills:skill-creator`: the same request with and without the skill, one check per file, and a change after reading the transcripts. Its viewer was not used, because nobody was there to look at it.
- `test-driven-development`: each planted failure was seen failing before the runs, and the skill's step "prove that it can still fail" follows its rule that a test that was never red proves nothing.
- `debugging-and-error-recovery`: steps 4 to 7 of the skill (reproduce, correct the cause, verify), and the output of tests as data.
- `documentation-and-adrs`: each claim of the section was compared with the transcripts and diffs.
