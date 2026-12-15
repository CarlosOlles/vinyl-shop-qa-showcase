// Root build: it builds nothing itself and only pins the plugins the modules use.
//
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
