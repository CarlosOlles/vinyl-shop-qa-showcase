// API end-to-end tests (REST Assured + JUnit) that run against an already running
// app. This module deliberately has no dependency on :app: it can only reach the
// service through HTTP, exactly like a real client. Task 09 adds the suite.

plugins {
    java
}

java {
    toolchain {
        // Same Java 25 LTS toolchain as :app (decision D7, ADR 0006).
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get().toInt())
    }
}

tasks.test {
    useJUnitPlatform()
}
