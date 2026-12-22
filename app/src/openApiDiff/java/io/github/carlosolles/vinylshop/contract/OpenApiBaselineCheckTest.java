package io.github.carlosolles.vinylshop.contract;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The verdicts of {@link OpenApiBaselineCheck}: which differences between the
 * committed OpenAPI baseline and the live spec fail the build, and as which kind.
 *
 * <p><b>Layer:</b> unit (two small specs as text; no Spring context, no Docker).
 *
 * <p><b>Risk covered:</b> a check that is always green or gives the wrong advice: a
 * breaking change announced as harmless (the author would run
 * {@code updateOpenApiBaseline} without a second thought), or a difference that
 * openapi-diff does not look at and that would leave the baseline stale.
 *
 * <p><b>Why this layer:</b> the verdict depends only on the two texts. The export and
 * the Gradle wiring around it run for real in every build.
 *
 * <p><b>Real vs mocked:</b> the real openapi-diff; nothing is mocked.
 */
class OpenApiBaselineCheckTest {

    private static final String BASELINE = """
            openapi: 3.0.1
            info:
              title: Shop
              version: v0
            paths:
              /records:
                get:
                  parameters:
                  - in: query
                    name: format
                    required: false
                    schema:
                      type: string
                      enum:
                      - LP
                      - EP
                  responses:
                    "200":
                      description: The record.
                      content:
                        application/json:
                          schema:
                            $ref: "#/components/schemas/Record"
              /facets:
                get:
                  responses:
                    "200":
                      description: The facets.
            components:
              schemas:
                Record:
                  type: object
                  properties:
                    stock:
                      type: integer
                      example: 3
                    title:
                      type: string
                  required:
                  - stock
                  - title
            """;

    @Test
    void identicalSpecsPass() {
        assertThat(OpenApiBaselineCheck.compare(BASELINE, BASELINE)).isEmpty();
    }

    /** Edge case: a checkout that ignored .gitattributes is not an API change. */
    @Test
    void lineEndingsAreNotADifference() {
        assertThat(OpenApiBaselineCheck.compare(BASELINE.replace("\n", "\r\n"), BASELINE)).isEmpty();
    }

    @Test
    void renamedResponseFieldIsBreaking() {
        assertBreaking(BASELINE.replace("title:\n", "name:\n").replace("- title", "- name"));
    }

    @Test
    void changedResponseFieldTypeIsBreaking() {
        assertBreaking(BASELINE.replace("type: integer", "type: string"));
    }

    @Test
    void narrowedRequestEnumIsBreaking() {
        assertBreaking(BASELINE.replace("          - EP\n", ""));
    }

    @Test
    void removedEndpointIsBreaking() {
        assertBreaking(BASELINE.replaceFirst("(?s)  /facets:.*?(?=components:)", ""));
    }

    @Test
    void addedResponseFieldIsNotBreaking() {
        assertNonBreaking(BASELINE.replace(
                "        title:\n", "        label:\n          type: string\n        title:\n"));
    }

    /** Edge case: openapi-diff ignores examples, but the baseline would still be stale. */
    @Test
    void differenceThatOpenApiDiffIgnoresStillFails() {
        assertNonBreaking(BASELINE.replace("example: 3", "example: 4"));
    }

    private static void assertBreaking(String live) {
        assertThat(live).as("the edit changed the spec").isNotEqualTo(BASELINE);
        assertThat(OpenApiBaselineCheck.compare(BASELINE, live)).get().asString()
                .contains("BREAKING CHANGE")
                .contains("explain it in the pull request");
    }

    private static void assertNonBreaking(String live) {
        assertThat(live).as("the edit changed the spec").isNotEqualTo(BASELINE);
        assertThat(OpenApiBaselineCheck.compare(BASELINE, live)).get().asString()
                .contains("NON-BREAKING CHANGE")
                .contains("./gradlew updateOpenApiBaseline")
                .contains("First difference: line");
    }
}
