// The Spring Boot service. Task 03 applies the Spring Boot plugin and adds the
// application; for now the module only fixes the Java version.

plugins {
    java
}

java {
    toolchain {
        // Java 25 LTS (decision D7, ADR 0006). The toolchain compiles and runs the
        // tests on Java 25 whatever JDK started Gradle; the version comes from the
        // catalog so app and api-tests cannot drift apart.
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get().toInt())
    }
}

tasks.test {
    useJUnitPlatform()
}
