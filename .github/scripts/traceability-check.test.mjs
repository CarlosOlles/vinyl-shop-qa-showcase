/**
 * Unit tests for the check of docs/traceability.md.
 *
 * - Pyramid layer: unit, of the pipeline's own code (`node --test .github/scripts/*.test.mjs`).
 * - Risk covered: a check that passes without checking. A reference it cannot read, or a
 *   helper it takes for a test, would leave a wrong reference in the document unnoticed.
 * - Why this layer: comparing texts is pure logic. In the pipeline the document is normally
 *   right, so a check that never fails would look the same there.
 * - Real / mocked: the script and the file system are real. The document and the tests it
 *   names are short copies of what the repository has.
 */
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { afterEach, beforeEach, describe, it } from 'node:test';
import { checkTraceability } from './traceability-check.mjs';

const DOCUMENT = `# Traceability

| Story | Scenarios | Unit | Slice | Service | Contract | API | UI |
|---|---|---|---|---|---|---|---|
| [#8 Catalogue](https://example.test/8) | 2 | 2 | 0 | 0 | 0 | 0 | 1 |
| [#12 Cart](https://example.test/12) | 1 | 0 | 1 | 0 | 0 | 0 | 0 |

The other tests are in [\`OtherTest\`](../app/OtherTest.java).

## Catalogue ([#8](https://example.test/8))

| Scenario | Tests |
|---|---|
| First page | **Unit:** [\`CartTest\`][CartTest] \`adds\`, \`addsMany\`; [\`cart.test.ts\`][cart.test.ts] \`shows the API's total\`<br>**UI:** [\`cart.spec.ts\`][cart.spec.ts] \`survives a reload\` |
| Page past the last one | **Unit:** [\`cart.test.ts\`][cart.test.ts] \`refuses "%s"\` |

## Cart ([#12](https://example.test/12))

| Scenario | Tests |
|---|---|
| Remove a line | **Slice:** [\`CartTest\`][CartTest] \`removes\` |

## Known gap

[CartTest]: ../app/CartTest.java
[cart.test.ts]: ../frontend/cart.test.ts
[cart.spec.ts]: ../e2e/cart.spec.ts
`;

const JAVA = `class CartTest {
    @Test
    void adds() {
        helper();
    }

    @ParameterizedTest(name = "{0} (of many) -> {1}")
    @CsvSource({
        // Not a method (only a comment).
        "1, some text (in brackets)",
    })
    void addsMany(int quantity, String text) {}

    @Nested
    class Removing {
        @Test
        @DisplayName("a name for people")
        void removes() throws Exception {}
    }

    private void helper() {}

    /*
    @Test
    void commentedOut() {}
    */
}
`;

const VITEST = `describe('the cart', () => {
  it("shows the API's total", () => {});

  it.each<Row>([
    ['a (b)', call('x')],
  ])('refuses "%s"', (raw) => {});

  // it('is commented out', () => {});
});
`;

const PLAYWRIGHT = `test(
  'survives a reload',
  { tag: '@regression' },
  async ({ page }) => {
    await test.step('reload', async () => {});
  },
);
`;

let root;
const write = (path, content) => {
  mkdirSync(dirname(join(root, path)), { recursive: true });
  writeFileSync(join(root, path), content);
};
const problems = () => checkTraceability(root).problems;
/** The document with one change. Fails when the text to change is not there. */
const writeDocument = (from, to) => {
  assert.ok(DOCUMENT.includes(from));
  write('docs/traceability.md', DOCUMENT.replace(from, to));
};

beforeEach(() => {
  root = mkdtempSync(join(tmpdir(), 'traceability-'));
  write('docs/traceability.md', DOCUMENT);
  write('app/CartTest.java', JAVA);
  write('app/OtherTest.java', '');
  write('frontend/cart.test.ts', VITEST);
  write('e2e/cart.spec.ts', PLAYWRIGHT);
});
afterEach(() => rmSync(root, { recursive: true, force: true }));

describe('references', () => {
  it('finds plain, parameterised and nested tests in Java, Vitest and Playwright', () => {
    assert.deepEqual(checkTraceability(root), { scenarios: 3, references: 6, problems: [] });
  });

  // Windows checkouts can have CRLF line endings.
  it('reads files with Windows line endings', () => {
    write('docs/traceability.md', DOCUMENT.replaceAll('\n', '\r\n'));
    write('app/CartTest.java', JAVA.replaceAll('\n', '\r\n'));
    write('frontend/cart.test.ts', VITEST.replaceAll('\n', '\r\n'));
    assert.deepEqual(problems(), []);
  });

  for (const [form, file, source, from, to, name] of [
    ['a JUnit test', 'app/CartTest.java', JAVA, 'void adds(', 'void addsOne(', 'adds'],
    ['a parameterised JUnit test', 'app/CartTest.java', JAVA, 'void addsMany(', 'void addsAll(', 'addsMany'],
    ['a nested JUnit test', 'app/CartTest.java', JAVA, 'void removes(', 'void drops(', 'removes'],
    ['a Vitest test', 'frontend/cart.test.ts', VITEST, "API's total", 'total', "shows the API's total"],
    ['a parameterised Vitest test', 'frontend/cart.test.ts', VITEST, 'refuses', 'rejects', 'refuses "%s"'],
    ['a Playwright test', 'e2e/cart.spec.ts', PLAYWRIGHT, 'survives', 'outlives', 'survives a reload'],
  ]) {
    it(`names ${form} that was renamed, and its file`, () => {
      write(file, source.replace(from, to));
      const [problem, ...others] = problems();
      assert.ok(problem.includes(`"${name}"`) && problem.includes(file), problem);
      assert.deepEqual(others, []);
    });
  }

  // Each of these is in the file, but none is a test that runs.
  for (const [what, reference, replacement] of [
    ['a helper method', '`adds`', '`helper`'],
    ['a JUnit test in a comment', '`adds`', '`commentedOut`'],
    ['a describe block', "`shows the API's total`", '`the cart`'],
    ['a Vitest test in a comment', "`shows the API's total`", '`is commented out`'],
    ['a step of a Playwright test', '`survives a reload`', '`reload`'],
  ]) {
    it(`does not take ${what} for a test`, () => {
      writeDocument(reference, replacement);
      assert.equal(problems().length, 1);
      assert.ok(problems()[0].includes(replacement.slice(1, -1)));
    });
  }

  it('names a deleted file once, and not each of its tests', () => {
    rmSync(join(root, 'app/CartTest.java'));
    assert.deepEqual(problems(), ['The file app/CartTest.java does not exist']);
  });

  it('checks the files linked in the text too', () => {
    rmSync(join(root, 'app/OtherTest.java'));
    assert.deepEqual(problems(), ['The file app/OtherTest.java does not exist']);
  });

  it('names a file reference without a link definition', () => {
    writeDocument('[cart.spec.ts]: ../e2e/cart.spec.ts\n', '');
    assert.deepEqual(problems(), ['"First page": [cart.spec.ts] has no link at the end of the document']);
  });

  // Skipping what it cannot read would leave that reference unchecked.
  for (const [what, from, to] of [
    ['a test without backticks', '`removes`', 'removes'],
    ['a scenario without tests', '**Slice:** [`CartTest`][CartTest] `removes`', 'None'],
    ['an unknown layer', '**Slice:**', '**Slices:**'],
  ]) {
    it(`refuses ${what}`, () => {
      writeDocument(from, to);
      assert.ok(problems().some((problem) => problem.startsWith('"Remove a line": cannot read')));
    });
  }
});

describe('summary table', () => {
  for (const [what, from, to] of [
    ['a wrong number of scenarios', '| 2 | 2 | 0 |', '| 3 | 2 | 0 |'],
    ['a wrong number for a layer', '| 2 | 2 | 0 |', '| 2 | 1 | 0 |'],
    ['a scenario added only to the detailed table', '\n## Cart', '| New | **API:** [`CartTest`][CartTest] `adds` |\n## Cart'],
  ]) {
    it(`names the story with ${what}`, () => {
      writeDocument(from, to);
      assert.equal(problems().length, 1);
      assert.match(problems()[0], /^Summary table: .*#8 Catalogue/);
    });
  }

  it('names a story that is missing from it', () => {
    writeDocument('| [#12 Cart](https://example.test/12) | 1 | 0 | 1 | 0 | 0 | 0 | 0 |\n', '');
    assert.equal(problems().length, 1);
    assert.match(problems()[0], /^Summary table: .*#12 Cart/);
  });

  it('names a story that has no detailed table', () => {
    writeDocument('## Cart ([#12](https://example.test/12))', '## Cart');
    assert.ok(problems().some((problem) => /^Summary table: .*#12 Cart/.test(problem)));
  });

  // Without the header, nobody knows which layer each number belongs to.
  it('fails when its columns change', () => {
    writeDocument('| Unit | Slice |', '| Slice | Unit |');
    assert.ok(problems().some((problem) => problem.startsWith('Summary table: ')));
  });
});

describe('command line', () => {
  const run = () =>
    spawnSync(process.execPath, [fileURLToPath(new URL('traceability-check.mjs', import.meta.url))], {
      cwd: root,
      encoding: 'utf8',
    });

  it('passes and says what it checked', () => {
    const { status, stdout } = run();
    assert.equal(status, 0);
    assert.match(stdout, /6 test references in 3 scenarios/);
  });

  it('fails and prints the problems', () => {
    rmSync(join(root, 'e2e/cart.spec.ts'));
    const { status, stderr } = run();
    assert.equal(status, 1);
    assert.match(stderr, /The file e2e\/cart\.spec\.ts does not exist/);
  });
});
