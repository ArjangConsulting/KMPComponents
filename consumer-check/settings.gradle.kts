// A standalone consumer of the published `components` artifact, compiled with the previous Kotlin minor.
// Inline functions such as ScrollableForm are compiled by the consumer's compiler, not the library's.
// Run from the repository root:
//   ./gradlew :components:publishKotlinMultiplatformPublicationToMavenLocal \
//     :components:publishJvmPublicationToMavenLocal -PVERSION_NAME=0.0.0-consumer-check -PRELEASE_SIGNING_ENABLED=false
//   ./gradlew -p consumer-check compileKotlin

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    val consumerKotlin = providers.gradleProperty("consumerKotlin").get()
    // Compose stays on the library's own version; only the compiler is older.
    val composeVersion =
        Regex("""(?m)^compose = "(.+)"$""")
            .find(file("../gradle/libs.versions.toml").readText())
            ?.groupValues
            ?.get(1)
            ?: error("No compose version in ../gradle/libs.versions.toml")
    resolutionStrategy.eachPlugin {
        when (requested.id.id) {
            "org.jetbrains.kotlin.jvm", "org.jetbrains.kotlin.plugin.compose" -> useVersion(consumerKotlin)
            "org.jetbrains.compose" -> useVersion(composeVersion)
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal {
            content { includeModuleByRegex("io\\.github\\.maniramezan\\.kmpcomponents", ".*") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "consumer-check"
