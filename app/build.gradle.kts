// The Spring Boot service: REST API, OpenAPI docs and Actuator health. Later
// tasks add Flyway (04), Testcontainers (05) and the static frontend (07).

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
    // Generates /v3/api-docs from the controllers and serves Swagger UI.
    implementation(libs.springdoc.openapi.webmvc.ui)

    runtimeOnly(libs.postgresql)

    // spring-boot-starter-test (JUnit, AssertJ, Mockito) plus MockMvc support.
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
