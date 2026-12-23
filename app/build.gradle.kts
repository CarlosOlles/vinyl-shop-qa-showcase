// The Spring Boot service: REST API, OpenAPI docs, Actuator health and the static
// frontend built from ../frontend (one deployable, ADR 0003).

import com.github.gradle.node.npm.task.NpmTask
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    java
    // Line and branch coverage of the Java tests; comes with Gradle (Task 33).
    // https://docs.gradle.org/current/userguide/jacoco_plugin.html
    jacoco
    // Plugin versions come from the root build (gradle/libs.versions.toml).
    alias(libs.plugins.spring.boot)
    // Imports the Spring Boot BOM, so the Boot-managed libraries below need no version.
    // https://docs.spring.io/spring-boot/gradle-plugin/managing-dependencies.html
    alias(libs.plugins.spring.dependency.management)
    // Runs the frontend's npm scripts from Gradle, so one `./gradlew build` (or
    // `:app:bootJar`) produces the jar with the frontend inside (Task 07).
    // https://github.com/node-gradle/gradle-node-plugin/blob/main/docs/usage.md
    alias(libs.plugins.node)
    // Mutation testing of the business rules (Task 33).
    // https://github.com/szpak/gradle-pitest-plugin
    alias(libs.plugins.pitest)
}

java {
    toolchain {
        // Java 25 LTS (decision D7, ADR 0006). The toolchain compiles and runs the
        // tests on Java 25 whatever JDK started Gradle; the version comes from the
        // catalog so app and api-tests cannot drift apart.
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get().toInt())
    }
}

dependencies {
    // Spring MVC + embedded Tomcat. Boot 4 renamed "starter-web" to "starter-webmvc".
    implementation(libs.spring.boot.starter.webmvc)
    // /actuator/health: the liveness check for Docker Compose, CI and Render.
    implementation(libs.spring.boot.starter.actuator)
    // Bean Validation for controller parameters and bodies (@Min on page and size).
    // Spring MVC validates constrained parameters itself (built-in method
    // validation, no @Validated on the class); GlobalExceptionHandler turns the
    // failures into 400s naming the parameter (docs/api-conventions.md, section 7).
    implementation(libs.spring.boot.starter.validation)
    // JPA + Hikari for the repository layer. The datasource is configured only
    // from environment variables (application.yml); Flyway owns the schema (Task 04).
    implementation(libs.spring.boot.starter.data.jpa)
    // Schema migrations from src/main/resources/db/migration, run on startup.
    // https://docs.spring.io/spring-boot/how-to/data-initialization.html
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.database.postgresql)
    // Generates /v3/api-docs from the controllers and serves Swagger UI.
    implementation(libs.springdoc.openapi.webmvc.ui)

    runtimeOnly(libs.postgresql)

    // spring-boot-starter-test (JUnit, AssertJ, Mockito) plus MockMvc support.
    testImplementation(libs.spring.boot.starter.webmvc.test)
    // @DataJpaTest slice for the repository tests (Task 16). Boot 4 moved it into its
    // own test starter; the tests run it on the Testcontainers PostgreSQL below, never
    // on an embedded database (ADR 0001).
    // https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide
    testImplementation(libs.spring.boot.starter.data.jpa.test)
    // Real PostgreSQL for integration tests, never H2 (ADR 0001). The container is
    // a Spring bean wired with @ServiceConnection (support/PostgresTestcontainer),
    // so it starts once per cached test context. Needs a running Docker engine.
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    // Pact provider verification (Task 29, decision D11). The artifact is still called
    // junit5; pact-jvm 4.7.7 runs on the JUnit 6 and Java 25 used here.
    // https://github.com/pact-foundation/pact-jvm/blob/4_7_7/provider/junit5/README.md
    testImplementation(libs.pact.provider.junit5)
    testRuntimeOnly(libs.junit.platform.launcher)
    // Writes the results of the Allure report (Task 36). JUnit finds it on the classpath.
    testRuntimeOnly(platform(libs.allure.bom))
    testRuntimeOnly(libs.allure.junit.platform)

    constraints {
        // Security floor for libraries of pact-jvm (gradle/libs.versions.toml). All three,
        // because Bouncy Castle's modules must have the same version.
        testRuntimeOnly(libs.bouncycastle.bcprov)
        testRuntimeOnly(libs.bouncycastle.bcpkix)
        testRuntimeOnly(libs.bouncycastle.bcutil)
    }
}

tasks.test {
    useJUnitPlatform {
        // openapi: OpenApiSpecExportTest only produces the input of openApiCheck.
        // contract: the Pact provider verification is a suite of its own (D11).
        // Both have their own task below.
        excludeTags("openapi", "contract")
    }
    // NoDisabledTestsTest reads the test sources of every module, and Gradle cannot see
    // that: without this, disabling a test in api-tests would leave this task up to date.
    inputs.files(rootProject.fileTree(rootProject.projectDir) { include("*/src/*/java/**/*.java") })
        .withPropertyName("testSourcesOfEveryModule")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    // By default the log shows only the exception's class: the names of the disabled tests,
    // like any other assertion message, would be in the HTML report alone.
    testLogging { exceptionFormat = TestExceptionFormat.FULL }
}

// --- Test quality: coverage and mutation testing (Task 33) -----------------------
// The thresholds are the owner's, from CONSTRAINTS.md; never lower one, and never
// add an exclusion, to make a build pass (rule F4). Both gates run at night, so
// `check` does not depend on them (ADR 0002).
// See docs/test-strategy.md, "Mutation testing" and "Coverage".

jacoco {
    // Pinned: the instrumentation must understand the Java 25 class files, and the
    // default changes with each Gradle version.
    toolVersion = libs.versions.jacoco.get()
}

// Both tasks read what the `test` task recorded: unit and integration tests, not
// the contract or OpenAPI export runs. Those check the shape of the API, so counting
// them would show business code as covered that no test of its behaviour runs.
tasks.jacocoTestReport {
    // The plugin does not run the tests by itself; without this, the report would be
    // skipped on a clean checkout or show an old run.
    dependsOn(tasks.test)
    reports {
        html.required = true // For people: build/reports/jacoco/test/html/index.html
        xml.required = true // For tools: build/reports/jacoco/test/jacocoTestReport.xml
    }
}

tasks.jacocoTestCoverageVerification {
    // The report first: it is needed most when a limit below fails the build.
    dependsOn(tasks.test, tasks.jacocoTestReport)
    violationRules {
        // One rule for the whole module (the default element, BUNDLE), nothing excluded.
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = "0.70".toBigDecimal()
            }
        }
    }
}

// PIT changes the compiled code in small ways, one at a time (each changed copy is a
// "mutant": `<` becomes `<=`, a returned value becomes null, a call is removed), and
// runs the tests that cover that line. If a test fails, the mutant is "killed": the
// tests would notice that bug. If all pass, it "survived": the line is executed, but
// nothing checks what it does. "No coverage" means that no unit test runs the line.
pitest {
    pitestVersion = libs.versions.pitest.asProvider().get()
    // Lets PIT discover tests through the JUnit Platform, which JUnit 6 also uses.
    junit5PluginVersion = libs.versions.pitest.junit5.plugin.get()
    // The launcher is already declared above, in the version Spring Boot manages. Plugin
    // 1.19.0 cannot see managed versions and would add 1.14, which cannot run JUnit 6
    // ("did not pass without mutation"); also for `test`. Fixed upstream in 1.20.0.
    // https://github.com/szpak/gradle-pitest-plugin/blob/master/CHANGELOG.md
    addJUnitPlatformLauncher = false
    // Only the business rules. In controllers, repositories and configuration most
    // mutants are about framework wiring, which only slow Spring tests can notice.
    targetClasses = listOf(
        "io.github.carlosolles.vinylshop.domain.*",
        "io.github.carlosolles.vinylshop.service.*",
    )
    // Only the plain unit tests of those packages. PIT runs tests again for every
    // mutant; with a Spring context and a PostgreSQL container the run would no longer
    // fit in the nightly. It also keeps the question clear: do the *unit* tests notice?
    targetTests = listOf(
        "io.github.carlosolles.vinylshop.domain.*",
        "io.github.carlosolles.vinylshop.service.*",
    )
    // In these packages the tests that need Spring and Docker are named *IntegrationTest.
    excludedTestClasses = listOf("*IntegrationTest")
    // Percentage of mutants killed; below it the task fails.
    mutationThreshold = 80
    threads = 4
    // HTML for people (build/reports/pitest/index.html), XML for tools. No folder per
    // run, so the path is always the same.
    outputFormats = listOf("HTML", "XML")
    timestampedReports = false
    // PIT repeats the tests for every mutant. Those runs are not results of the
    // regression, so the Allure listener stays off here.
    // https://docs.junit.org/current/user-guide/#launcher-api-listeners-custom-deactivation
    jvmArgs = listOf("-Djunit.platform.execution.listeners.deactivate=io.qameta.allure.*")
}

// --- Allure results (Task 36) ---------------------------------------------------
// Raw results for the report that the nightly builds (allure/README.md). One folder per
// task, emptied first: Allure gives its files random names, so the results of older runs
// would pile up. Declared as an output, so a deleted folder makes the task run again.
tasks.withType<Test>().configureEach {
    val allureResults = layout.buildDirectory.dir("allure-results/$name")
    systemProperty("allure.results.directory", allureResults.get().asFile.path)
    outputs.dir(allureResults).withPropertyName("allureResults")
    doFirst { delete(allureResults) }
}

// --- OpenAPI baseline (Task 23, decision D6, ADR 0004) --------------------------
// openApiExport writes the live spec, openApiCheck fails if it differs in any way
// from the committed docs/openapi.yaml, updateOpenApiBaseline accepts the change.
// See docs/test-strategy.md, "OpenAPI baseline".

val openApiBaseline = rootProject.layout.projectDirectory.file("docs/openapi.yaml")
val exportedOpenApiSpec = layout.buildDirectory.file("openapi/openapi.yaml")

// The spec only exists in the running application, which needs PostgreSQL, so a
// test with Testcontainers exports it (the reasons are in OpenApiSpecExportTest).
// https://docs.gradle.org/current/userguide/java_testing.html
val openApiExport = tasks.register<Test>("openApiExport") {
    group = "verification"
    description = "Writes the live OpenAPI spec to build/openapi/openapi.yaml (needs Docker)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("openapi") }
    outputs.file(exportedOpenApiSpec)
}

testing {
    suites {
        // The comparison and its unit tests, in src/openApiDiff. A suite of its own
        // because openapi-diff needs swagger-core 2.x and springdoc 3.x runs on
        // swagger-core 3.x: on one classpath Gradle would pick a single version, and
        // either the comparison or the exported spec would use the wrong one.
        // https://docs.gradle.org/current/userguide/jvm_test_suite_plugin.html
        register<JvmTestSuite>("openApiDiff") {
            useJUnitJupiter(libs.versions.junit)
            dependencies {
                implementation(libs.openapi.diff.core)
                runtimeOnly(libs.slf4j.nop)
                runtimeOnly(platform(libs.allure.bom))
                runtimeOnly(libs.allure.junit.platform)
                implementation(libs.assertj.core)
            }
        }
    }
}

dependencies {
    constraints {
        // Security floors for libraries of openapi-diff (gradle/libs.versions.toml).
        "openApiDiffImplementation"(libs.guava)
        "openApiDiffImplementation"(libs.rhino)
    }
}

val openApiCheck = tasks.register<JavaExec>("openApiCheck") {
    group = "verification"
    description = "Fails if the live OpenAPI spec differs from docs/openapi.yaml."
    dependsOn(openApiExport)
    classpath = sourceSets["openApiDiff"].runtimeClasspath
    mainClass = "io.github.carlosolles.vinylshop.contract.OpenApiBaselineCheck"
    args(openApiBaseline.asFile.path, exportedOpenApiSpec.get().asFile.path)
}

// The only way the baseline changes: on purpose, never as part of a build.
val updateOpenApiBaseline = tasks.register("updateOpenApiBaseline") {
    group = "verification"
    description = "Replaces docs/openapi.yaml with the live OpenAPI spec."
    dependsOn(openApiExport)
    inputs.file(exportedOpenApiSpec)
    outputs.file(openApiBaseline)
    doLast {
        // A plain byte copy keeps the LF line endings of the export.
        exportedOpenApiSpec.get().asFile.copyTo(openApiBaseline.asFile, overwrite = true)
    }
}

openApiCheck {
    // For `./gradlew updateOpenApiBaseline build`: compare with the new baseline.
    mustRunAfter(updateOpenApiBaseline)
}

tasks.check {
    dependsOn(openApiCheck, testing.suites.named("openApiDiff"))
}

// --- Frontend (Task 07, ADR 0003) -----------------------------------------------
// Gradle installs the frontend's dependencies, runs its unit tests and builds it
// with Vite; the output goes into the jar's static/ resources at build time. The
// generated files live only under build/ and frontend/dist/, never in src/.

val frontendDir = rootProject.layout.projectDirectory.dir("frontend")

node {
    // Download the exact Node version pinned in frontend/.nvmrc, the same file nvm
    // and actions/setup-node read, so Gradle, developers and CI never disagree and
    // building the jar needs only a JDK. The plugin needs an exact version
    // (x.y.z), which is why .nvmrc holds one instead of just the major.
    download = true
    version = providers.fileContents(frontendDir.file(".nvmrc")).asText.map { it.trim() }
    // The Node.js download repository is declared in settings.gradle.kts, because
    // the build forbids repositories added by a project or plugin.
    distBaseUrl = null
    // `npm ci` installs exactly what package-lock.json says and fails if the lock
    // file and package.json disagree, instead of silently updating the lock file.
    npmInstallCommand = "ci"
    nodeProjectDir = frontendDir.asFile
    // One shared Node download for the whole build, in the git-ignored root .gradle/.
    workDir = rootProject.layout.projectDirectory.dir(".gradle/nodejs").asFile
    npmWorkDir = rootProject.layout.projectDirectory.dir(".gradle/npm").asFile
}

// Everything the frontend's tests and build read: sources, pages and config files.
// Generated or installed folders are left out so they do not make the tasks rerun.
val frontendSources = fileTree(frontendDir) {
    exclude("node_modules/", "dist/", "coverage/", ".vite/", "pacts/", "allure-results/")
}

// Frontend unit tests (`npm test`: the Vitest `unit` project). The Pact consumer
// suite is not run here: it belongs to the contract tests (pactConsumerTest below).
// The JUnit XML report is the task's output, so Gradle skips the run when nothing
// in the frontend changed, and CI can publish it with the backend results.
val frontendTest = tasks.register<NpmTask>("frontendTest") {
    group = "verification"
    description = "Runs the frontend unit tests (npm test)."
    dependsOn(tasks.npmInstall)
    val report = layout.buildDirectory.file("test-results/frontendTest/vitest-junit.xml")
    npmCommand = listOf("test")
    args = report.map {
        listOf("--", "--reporter=default", "--reporter=junit", "--outputFile.junit=${it.asFile.absolutePath}")
    }
    inputs.files(frontendSources).withPathSensitivity(PathSensitivity.RELATIVE)
    // Outside frontend/, but filters.dom.test.ts compares its formats with the page's.
    inputs.file(openApiBaseline).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
}

// --- Contract tests (Pact, Tasks 28 and 29, decision D11, ADR 0004) --------------
// pactConsumerTest regenerates the committed contract from the frontend's API client;
// contractTest replays the contract against the running application. `check` runs
// only contractTest, against the committed file, so a normal build never rewrites
// it. The root task `./gradlew contractTest` runs both, in that order.
// See docs/test-strategy.md, "Contract testing".

val pactDir = frontendDir.dir("pacts")

val pactConsumerTest = tasks.register<NpmTask>("pactConsumerTest") {
    group = "verification"
    description = "Runs the frontend's Pact consumer tests and regenerates frontend/pacts."
    dependsOn(tasks.npmInstall)
    val report = layout.buildDirectory.file("test-results/pactConsumerTest/vitest-junit.xml")
    npmCommand = listOf("run", "test:pact")
    args = report.map {
        listOf(
            "--", "--reporter=default", "--reporter=junit", "--outputFile.junit=${it.asFile.absolutePath}",
            // Writes frontend/allure-results, for the Allure report (allure/README.md).
            "--reporter=allure-vitest/reporter",
        )
    }
    inputs.files(frontendSources).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
    // Declared, so a contract edited by hand makes the task run again and replace it.
    outputs.dir(pactDir)
}

val contractTest = tasks.register<Test>("contractTest") {
    group = "verification"
    description = "Verifies the running application against frontend/pacts (needs Docker)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("contract") }
    // Read from disk by the test, so Gradle must be told: a changed contract with
    // unchanged Java code has to be verified again.
    inputs.dir(pactDir).withPathSensitivity(PathSensitivity.RELATIVE)
    // Not dependsOn: the provider can be verified without running the frontend.
    mustRunAfter(pactConsumerTest)
    // Faster feedback first: a broken unit test is reported before the contract.
    shouldRunAfter(tasks.test)
    // pact-jvm reports usage to Google Analytics by default; this is its opt-out.
    // https://github.com/pact-foundation/pact-jvm/blob/4_7_7/README.md#test-analytics
    systemProperty("pact_do_not_track", "true")
}

tasks.check {
    dependsOn(contractTest)
}

// Type-checks and builds the three pages into frontend/dist (`npm run build`).
val frontendBuild = tasks.register<NpmTask>("frontendBuild") {
    group = "build"
    description = "Builds the frontend with Vite (npm run build)."
    dependsOn(tasks.npmInstall)
    // In `./gradlew build` the tests run first, so a failing test is reported
    // before the slower build; `bootJar` alone does not run them, like the Java tests.
    mustRunAfter(frontendTest)
    npmCommand = listOf("run", "build")
    inputs.files(frontendSources).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(frontendDir.dir("dist"))
}

tasks.check {
    dependsOn(frontendTest)
}

// Spring Boot serves classpath:/static/ as plain files: `/` is index.html (the
// welcome page), `/record.html` and `/cart.html` are themselves. No SPA fallback
// is needed because every screen is a real HTML file (D10, ADR 0005).
tasks.processResources {
    from(frontendBuild) {
        into("static")
    }
}

// Only the executable Boot jar is built. The extra "-plain" jar is not runnable
// and no module depends on :app, so dropping it leaves exactly one file in
// build/libs/ and `java -jar app/build/libs/*.jar` (and the image in Task 08)
// cannot pick the wrong one.
// https://docs.spring.io/spring-boot/gradle-plugin/packaging.html#packaging-executable.and-plain-archives
tasks.jar {
    enabled = false
}

// `./gradlew :app:bootRun` is only for a developer machine, so it runs with the
// `local` profile against the Compose database and reads the same git-ignored
// .env that Compose reads (ADR 0007). Without this, every developer would have to
// export DB_USERNAME and DB_PASSWORD by hand in each shell.
val localEnvFile = rootProject.layout.projectDirectory.file(".env")
tasks.named<JavaExec>("bootRun") {
    doFirst {
        val run = this as JavaExec
        val file = localEnvFile.asFile
        if (file.isFile) {
            file.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('=') }
                .forEach { line ->
                    val name = line.substringBefore('=').trim()
                    val value = line.substringAfter('=').trim().removeSurrounding("\"")
                    // A variable already set in the shell wins over .env, the same
                    // precedence Compose uses, so a one-off override still works.
                    if (System.getenv(name) == null) {
                        run.environment(name, value)
                    }
                }
        } else {
            logger.warn("No .env in the repository root: run `cp .env.example .env` first.")
        }
        if (System.getenv("SPRING_PROFILES_ACTIVE") == null) {
            run.environment("SPRING_PROFILES_ACTIVE", "local")
        }
    }
}
