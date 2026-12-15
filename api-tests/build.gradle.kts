// API end-to-end tests (REST Assured + JUnit) that run against an already running
// app: the Compose stack locally and in CI, the public URL after a deploy. This
// module deliberately has no dependency on :app: it can only reach the service
// through HTTP, exactly like a real client.
//
// The suite is split by JUnit tags and run by two dedicated tasks:
//   ./gradlew :api-tests:apiSmokeTest       only @Tag("smoke"): PR suite and post-deploy check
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
    // The Allure BOM comes with the Allure adapter in Task 36, not before.
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.rest.assured)
    // REST Assured 7 ships JSON path support (body("status", ...)) as a separate module.
    testImplementation(libs.rest.assured.json.path)
}

// The default `test` task is switched off: every test here needs a running app,
// so `./gradlew build` (which runs `check` -> `test`) must never execute them, or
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
