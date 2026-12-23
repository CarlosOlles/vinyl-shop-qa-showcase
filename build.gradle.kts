// Root build: it builds nothing itself. It pins the plugins the modules use and has
// one task, contractTest, for the contract chain that crosses frontend and backend.

buildscript {
    dependencies {
        // Security floors for libraries of the plugins below (gradle/libs.versions.toml):
        // Jackson 2 for node-gradle, Commons Lang for Spring Boot.
        classpath(platform(libs.jackson2.bom))
        constraints {
            classpath(libs.commons.lang3)
        }
    }
}

// Declaring every plugin here with `apply false` resolves each one once, from the
// version catalog, and loads it in a single classloader shared by all modules.
// Modules then apply a plugin by alias without a version, so two modules can
// never end up on different versions of the same plugin.
// https://docs.gradle.org/current/userguide/plugins.html#sec:subprojects_plugins_dsl
plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.allure) apply false
    alias(libs.plugins.node) apply false
}

// The whole contract chain (D11): the frontend's consumer tests regenerate the pact,
// then the application is verified against it. :app:contractTest is ordered after
// :app:pactConsumerTest in app/build.gradle.kts.
tasks.register("contractTest") {
    group = "verification"
    description = "Regenerates the Pact contract, then verifies the application against it (needs Docker)."
    dependsOn(":app:pactConsumerTest", ":app:contractTest")
}
