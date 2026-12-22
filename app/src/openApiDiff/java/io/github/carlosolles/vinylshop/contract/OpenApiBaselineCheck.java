package io.github.carlosolles.vinylshop.contract;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.openapitools.openapidiff.core.OpenApiCompare;
import org.openapitools.openapidiff.core.model.ChangedOpenApi;
import org.openapitools.openapidiff.core.output.ConsoleRender;

/**
 * Compares the live OpenAPI spec with the committed baseline
 * ({@code docs/openapi.yaml}); the Gradle task {@code openApiCheck} runs it.
 *
 * <p>Any difference fails, so the baseline the API tests validate against (Task 30)
 * is never stale. The texts decide <em>whether</em> something changed, because
 * openapi-diff does not look at everything (examples, for instance); openapi-diff
 * decides <em>which kind</em> of change it is and describes it.
 * https://github.com/OpenAPITools/openapi-diff#readme
 *
 * <p>Decisions: D6 and ADR 0004,
 * {@code docs/adr/0004-pact-in-addition-to-openapi-checks.md}.
 */
public final class OpenApiBaselineCheck {

    private OpenApiBaselineCheck() {}

    /** Arguments: the baseline file and the live spec file. Exits with 1 if they differ. */
    public static void main(String[] args) throws IOException {
        Path baseline = Path.of(args[0]);
        Path live = Path.of(args[1]);
        if (!Files.exists(baseline)) {
            fail("There is no OpenAPI baseline at " + baseline
                    + ". Create it with ./gradlew updateOpenApiBaseline and commit it.");
        }
        compare(Files.readString(baseline), Files.readString(live)).ifPresent(OpenApiBaselineCheck::fail);
    }

    private static void fail(String message) {
        System.err.println(message);
        System.exit(1);
    }

    /** What to tell the developer, or empty when the specs are the same. */
    static Optional<String> compare(String baseline, String live) {
        String expected = baseline.replace("\r\n", "\n");
        String actual = live.replace("\r\n", "\n");
        if (expected.equals(actual)) {
            return Optional.empty();
        }
        ChangedOpenApi diff = OpenApiCompare.fromContents(expected, actual);
        String verdict = diff.isIncompatible()
                ? """
                  BREAKING CHANGE: the live API breaks clients of docs/openapi.yaml.
                  If it is not intended, fix the code. If it is, it needs a deliberate decision: \
                  explain it in the pull request, then run ./gradlew updateOpenApiBaseline and commit the result."""
                : """
                  NON-BREAKING CHANGE: the live API differs from docs/openapi.yaml, but existing clients keep working.
                  Run ./gradlew updateOpenApiBaseline and commit the result.""";
        return Optional.of(verdict + "\n\n" + firstDifference(expected, actual) + "\n\n" + report(diff));
    }

    /** Locates the change even when openapi-diff has nothing to report about it. */
    private static String firstDifference(String expected, String actual) {
        String[] before = expected.split("\n", -1);
        String[] after = actual.split("\n", -1);
        int line = 0;
        while (line < before.length && line < after.length && before[line].equals(after[line])) {
            line++;
        }
        return "First difference: line " + (line + 1)
                + "\n  docs/openapi.yaml: " + (line < before.length ? before[line].strip() : "(end of file)")
                + "\n  live spec:         " + (line < after.length ? after[line].strip() : "(end of file)");
    }

    private static String report(ChangedOpenApi diff) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // The renderer closes the writer itself.
        new ConsoleRender().render(diff, new OutputStreamWriter(out, StandardCharsets.UTF_8));
        return out.toString(StandardCharsets.UTF_8);
    }
}
