// API end-to-end tests (REST Assured + JUnit) that run against an already running
// app: the Compose stack locally and in CI, or any other base URL. This module
// deliberately has no dependency on :app: it can only reach the service
// through HTTP, exactly like a real client.
//
// The suite is split by JUnit tags and run by two dedicated tasks:
//   ./gradlew :api-tests:apiSmokeTest       only @Tag("smoke"): PR suite
//   ./gradlew :api-tests:apiRegressionTest  every test in the module: nightly regression
// The base URL comes from -Dapi.baseUrl or API_BASE_URL (default http://localhost:8080),
// see src/test/java/.../support/ApiConfig.java.

plugins {
    java
}

java {
    toolchain {
        // Same Java 25 LTS toolchain as :app (decision D7, ADR 0006).
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get().toInt())
    }
}

dependencies {
    // This module does not get the Spring Boot BOM, so JUnit's own BOM pins the
    // JUnit artifacts below (same version Boot manages in :app, see the catalog).
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.rest.assured)
    // REST Assured 7 ships JSON path support (body("status", ...)) as a separate module.
    testImplementation(libs.rest.assured.json.path)
    // Validates every API response against docs/openapi.yaml (support/OpenApiValidation.java).
    testImplementation(libs.openapi.request.validator.restassured)
    // Readable failures when comparing whole lists (which record is missing or repeated).
    testImplementation(libs.assertj.core)
    // Writes the results of the Allure report (Task 36). JUnit finds it on the classpath.
    testRuntimeOnly(platform(libs.allure.bom))
    testRuntimeOnly(libs.allure.junit.platform)

    // Security floors for libraries of the OpenAPI validator (gradle/libs.versions.toml).
    testImplementation(platform(libs.jackson2.bom))
    constraints {
        testImplementation(libs.guava)
    }
}

// The committed baseline goes on the test classpath as openapi.yaml, so the tests
// always validate against the published contract and there is no second copy to
// keep in sync. It is the baseline and not the running app's /v3/api-docs on
// purpose: an app that changed its own spec would otherwise validate itself.
tasks.processTestResources {
    from(rootProject.layout.projectDirectory.file("docs/openapi.yaml"))
}

// The default `test` task is switched off: almost every test here needs a running
// app (OpenApiValidationTest, which checks the validator itself, does not), so
// `./gradlew build` (which runs `check` -> `test`) must never execute them, or
// a plain build would fail on any machine without the stack up. The tests still
// compile during `build`, so a broken test is caught without running it. This
// turns off a task, not a test: the same tests run through the two tasks below.
tasks.test {
    enabled = false
}

// Base URL of the app under test, forwarded from the Gradle command line
// (-Dapi.baseUrl=...) to the test JVM, which Gradle forks without the build's own
// system properties. API_BASE_URL needs no forwarding: the test JVM inherits the
// environment. ApiConfig resolves the property first, then the variable.
val apiBaseUrl = providers.systemProperty("api.baseUrl")

fun Test.configureApiTests(taskDescription: String) {
    group = "verification"
    description = taskDescription
    // Run the compiled classes of the `test` source set with its classpath.
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        apiBaseUrl.map { listOf("-Dapi.baseUrl=$it") }.getOrElse(emptyList())
    })
    // The result depends on the running app, which Gradle cannot see as an input,
    // so the tasks are never up to date: every invocation hits the API again.
    outputs.upToDateWhen { false }
    // Raw results for the Allure report (allure/README.md). Emptied first: Allure gives its
    // files random names, so the results of older runs would pile up.
    val allureResults = layout.buildDirectory.dir("allure-results/$name")
    systemProperty("allure.results.directory", allureResults.get().asFile.path)
    doFirst { delete(allureResults) }
}

tasks.register<Test>("apiSmokeTest") {
    configureApiTests("Runs the @Tag(\"smoke\") API tests against a running app.")
    useJUnitPlatform {
        includeTags("smoke")
    }
}

// The regression run selects every test instead of a "regression" tag, so a test
// whose tag was forgotten still runs at night, and the smoke tests are part of
// the full regression too.
tasks.register<Test>("apiRegressionTest") {
    configureApiTests("Runs every API test against a running app.")
    useJUnitPlatform()
}
