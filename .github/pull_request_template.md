<!--
  One PR per task or issue, branch named <type>/<ID>-<slug>, squash-merged into main.
  Title in conventional-commit form: <type>(<ID>): <short imperative summary>.
-->

## What changes

<!-- What this PR does and why, in a few lines. Mention anything reviewers should look at first. -->

## Linked issue

<!-- "Closes #123" for a story or bug this PR finishes, "Refs #123" otherwise. Add the task card if there is one. -->

Closes #

## Affected layers

<!-- Tick every layer this PR adds, changes or relies on for its evidence. -->

- [ ] Unit
- [ ] Integration slice (`@WebMvcTest`, `@DataJpaTest`)
- [ ] Service integration (`@SpringBootTest`)
- [ ] Contract (Pact, OpenAPI baseline)
- [ ] API E2E (REST Assured)
- [ ] UI E2E (Playwright)
- [ ] CI / build / tooling only
- [ ] Documentation only

## How it was tested

<!--
  Commands run and their results, new or changed tests (and why at that layer),
  and anything checked by hand. Never "it works on my machine" without evidence.
-->

## Checklist

- [ ] Each case is tested at the lowest layer that can catch it.
- [ ] New test classes/files have a header (layer, risk, why this layer, what is real and what is mocked).
- [ ] No skipped tests, weakened assertions or lowered thresholds; no `waitForTimeout`.
- [ ] Docs, ADRs and `docs/traceability.md` updated where needed.
- [ ] No secrets in the diff.
