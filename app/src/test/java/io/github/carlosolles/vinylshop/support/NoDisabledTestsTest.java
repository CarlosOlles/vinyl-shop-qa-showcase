package io.github.carlosolles.vinylshop.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * No JUnit test of the repository is switched off (rule F1 in {@code CONSTRAINTS.md}),
 * and the check that says so, {@link DisabledTestFinder}, sees every way to do it.
 *
 * <p><b>Layer:</b> unit (reads source files; no Spring context, no Docker).
 *
 * <p><b>Risk covered:</b> a test disabled to get a green build. The reports show a skipped
 * test only where it would have run: a disabled API regression test is missing from the
 * pull request, which runs the smoke tests only, and {@code @DisabledOnOs(WINDOWS)} is
 * never skipped on the Linux runners.
 *
 * <p><b>Why this layer:</b> the annotation is in the source, so nothing has to run to find
 * it. The API tests are covered too, without the running application they need. See
 * docs/test-strategy.md, "Disabled tests".
 *
 * <p><b>Real vs mocked:</b> the first two tests read the real test sources of every Gradle
 * module; the others give the finder small sources written here. Nothing is mocked.
 */
class NoDisabledTestsTest {

    /** Gradle runs tests with the module directory (app/) as working directory. */
    private static final Path REPOSITORY = Path.of("..");

    @Test
    void noTestOfTheRepositoryIsDisabled() throws IOException {
        assertThat(DisabledTestFinder.findInRepository(REPOSITORY))
                .as("disabled JUnit tests (CONSTRAINTS.md, F1): fix the test or the code instead")
                .isEmpty();
    }

    // Without this, a renamed folder would leave the test above with nothing to read, and green.
    @Test
    void theTestSourcesOfEveryModuleAreRead() throws IOException {
        assertThat(DisabledTestFinder.testSources(REPOSITORY))
                .extracting(path -> REPOSITORY.relativize(path).toString().replace('\\', '/'))
                .anyMatch(path -> path.startsWith("app/src/test/java/"))
                .anyMatch(path -> path.startsWith("app/src/openApiDiff/java/"))
                .anyMatch(path -> path.startsWith("api-tests/src/test/java/"))
                .noneMatch(path -> path.contains("/src/main/"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "@Disabled @Test void name() {}",
        "@Test @Disabled(\"flaky\") void name() {}",
        "@Disabled @ParameterizedTest @ValueSource(ints = {1, 2}) void name(int i) {}",
        "@Disabled @RepeatedTest(2) void name() {}",
        "@Disabled @TestFactory List<DynamicTest> name() { return List.of(); }",
        "@org.junit.jupiter.api.Disabled @Test void name() {}",
        "@EnabledIfEnvironmentVariable(named = \"A\", matches = \"b\") @Test void name() {}",
        "@EnabledIf(\"condition\") @Test void name() {}",
        "@DisabledOnOs(OS.WINDOWS) @Test void name() {}",
        "@DisabledForJreRange(min = JRE.JAVA_21) @Test void name() {}",
        "@Ignore @Test void name() {}",
        "@Test void name() { assumeTrue(false); }",
        "@Test void name() { Assumptions.assumeFalse(true); }",
        "@Test void name() { assumingThat(false, () -> check()); }",
        "@Test void name() { Assumptions.abort(\"later\"); }",
    })
    void everyWayToDisableAMethodIsFoundAndNamed(String method) {
        assertThat(find("class CartTest { @Test void runs() {} " + method + " }"))
                .singleElement()
                .asString()
                .startsWith("CartTest.name: ");
    }

    @Test
    void aDisabledClassIsFoundAndNamed() {
        assertThat(find("@Disabled class CartTest { @Test void name() {} }"))
                .containsExactly("CartTest: @Disabled (CartTest.java:1)");
    }

    @Test
    void aDisabledNestedClassIsNamedWithItsOuterClass() {
        assertThat(find("""
                class CartTest {
                    @Nested
                    @Disabled
                    class Adding { @Test void name() {} }
                }
                """)).containsExactly("CartTest.Adding: @Disabled (CartTest.java:3)");
    }

    // A composed annotation has a name of its own; it is caught where it is declared.
    @Test
    void anAnnotationThatDisablesTestsIsFoundWhereItIsDeclared() {
        assertThat(find("@Test @EnabledOnOs(OS.MAC) @interface TestOnMac {}"))
                .containsExactly("TestOnMac: @EnabledOnOs (CartTest.java:1)");
    }

    @Test
    void everyDisabledTestOfAFileIsListed() {
        assertThat(find("class CartTest { @Disabled @Test void a() {} @Disabled @Test void b() {} }")).hasSize(2);
    }

    // The words also appear in comments, in strings (as in this file) and in other names.
    @Test
    void textThatOnlyLooksLikeADisabledTestIsNotReported() {
        assertThat(find("""
                /** Never use {@code @Disabled}. */
                class CartTest {
                    // @Disabled
                    @Test void isDisabled() { String text = "@Disabled assumeTrue(false)"; }
                    @Test void searchIgnoresCase() { statistics.setStatisticsEnabled(true); }
                }
                """)).isEmpty();
    }

    // The parser continues after an error, and could miss the test it did not understand.
    @Test
    void aSourceThatCannotBeParsedFailsInsteadOfLookingClean() {
        assertThatThrownBy(() -> find("class CartTest { @Test void name( }"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CartTest.java");
    }

    private static List<String> find(String source) {
        return DisabledTestFinder.find("CartTest.java", source);
    }
}
