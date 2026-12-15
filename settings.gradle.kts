// Single Gradle build for every JVM module of the shop (decision D2: Gradle with
// the Kotlin DSL and the ./gradlew wrapper). The frontend is built by :app
// (Task 07), which runs its npm scripts and packages the output.

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    // Lets the Java toolchain (Java 25, decision D7) be downloaded automatically
    // when the machine running Gradle has no JDK 25 installed, so a fresh clone
    // and a CI runner build the same way. Plugins in the settings file are
    // resolved before the version catalog exists, so this is the one plugin
    // version that cannot live in gradle/libs.versions.toml.
    // https://docs.gradle.org/current/userguide/toolchains.html#sub:download_repositories
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    // All repositories are declared here, once; a module that declares its own
    // fails the build, so no module can quietly pull from another source.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        // Node.js downloads for the frontend build (Task 07). The node-gradle plugin
        // normally adds this repository itself, which FAIL_ON_PROJECT_REPOS forbids,
        // so it is declared here instead and app/build.gradle.kts sets
        // distBaseUrl = null. The content filter keeps every other dependency off it.
        // https://github.com/node-gradle/gradle-node-plugin/blob/main/docs/faq.md
        ivy {
            name = "Node.js"
            setUrl("https://nodejs.org/dist/")
            patternLayout {
                artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]")
            }
            metadataSources {
                artifact()
            }
            content {
                includeModule("org.nodejs", "node")
            }
        }
    }
}

rootProject.name = "vinyl-shop-qa-showcase"

// app: the Spring Boot service (REST API + static frontend), with its unit,
//      integration and provider contract tests.
// api-tests: REST Assured suite that runs against an already running app,
//      kept apart so it never sees the app's classes and only tests the HTTP API.
include("app", "api-tests")
