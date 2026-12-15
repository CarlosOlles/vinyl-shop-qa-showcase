// The Spring Boot service: REST API, OpenAPI docs and Actuator health. Task 07
// adds the static frontend.

plugins {
    java
    // Plugin versions come from the root build (gradle/libs.versions.toml).
    alias(libs.plugins.spring.boot)
    // Imports the Spring Boot BOM, so the Boot-managed libraries below need no version.
    // https://docs.spring.io/spring-boot/gradle-plugin/managing-dependencies.html
    alias(libs.plugins.spring.dependency.management)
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
    // Real PostgreSQL for integration tests, never H2 (ADR 0001). The container is
    // a Spring bean wired with @ServiceConnection (support/PostgresTestcontainer),
    // so it starts once per cached test context. Needs a running Docker engine.
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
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
