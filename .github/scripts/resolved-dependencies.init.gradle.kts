// Gradle init script for the dependency scan of the PR pipeline (Task 34). It lists
// every dependency version the build resolves in one file that osv-scanner can read,
// because the scanner reads neither build.gradle.kts nor the version catalog:
//
//   ./gradlew -I .github/scripts/resolved-dependencies.init.gradle.kts resolvedDependencies
//
// Included: the application, all tests and tools (JaCoCo, PIT), and the Gradle plugins,
// which run on every developer's machine and in CI. Output: build/scan/gradle.lockfile.
//
// The file only borrows the format of Gradle's dependency lock files. Real, committed
// lock files (or `--write-locks`, which also writes one in the repository root) would
// have to be regenerated in every dependency change, Dependabot's included, and the
// versions are already pinned in gradle/libs.versions.toml.
// https://docs.gradle.org/current/userguide/dependency_locking.html
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.UnresolvedDependencyResult

settingsEvaluated {
    val settingsPlugins = buildscript.configurations
    gradle.rootProject {
        tasks.register("resolvedDependencies") {
            notCompatibleWithConfigurationCache("Reads the configurations of every project while it runs")
            // A version may change without any change Gradle could see as an input.
            outputs.upToDateWhen { false }
            val lockfile = layout.buildDirectory.file("scan/gradle.lockfile")
            outputs.file(lockfile)
            doLast {
                val containers = listOf(settingsPlugins) +
                    allprojects.flatMap { listOf(it.buildscript.configurations, it.configurations) }
                val modules = sortedMapOf<String, MutableSet<String>>()
                containers.flatMap { it.toList() }.filter { it.isCanBeResolved }.forEach { configuration ->
                    val graph = configuration.incoming.resolutionResult
                    // The graph reports a dependency it could not resolve without failing;
                    // the scan would then miss it in silence.
                    graph.allDependencies.filterIsInstance<UnresolvedDependencyResult>().firstOrNull()?.let {
                        throw GradleException("Cannot resolve ${it.attempted} in ${configuration.name}", it.failure)
                    }
                    graph.allComponents.mapNotNull { it.id as? ModuleComponentIdentifier }.forEach {
                        modules.getOrPut("${it.group}:${it.module}:${it.version}") { sortedSetOf() }
                            .add(configuration.name)
                    }
                }
                lockfile.get().asFile.writeText(
                    modules.entries.joinToString("") { "${it.key}=${it.value.joinToString(",")}\n" },
                )
                logger.lifecycle("${modules.size} dependency versions written to ${lockfile.get().asFile}")
            }
        }
    }
}
