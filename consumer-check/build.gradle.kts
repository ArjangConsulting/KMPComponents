plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val composeVersion =
    Regex("""(?m)^compose = "(.+)"$""")
        .find(file("../gradle/libs.versions.toml").readText())
        ?.groupValues
        ?.get(1)
        ?: error("No compose version in ../gradle/libs.versions.toml")

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("io.github.maniramezan.kmpcomponents:components:0.0.0-consumer-check")
    implementation("org.jetbrains.compose.foundation:foundation:$composeVersion")
}
