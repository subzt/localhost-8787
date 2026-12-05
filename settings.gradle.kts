pluginManagement {
    if (providers.gradleProperty("namida").orNull == "true") {
        includeBuild("tmp/namida-integration/flutter/packages/flutter_tools/gradle")
    }
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    // Load Flutter's extension types in the settings classloader so Kotlin-based
    // native plugin scripts can see them across sibling projects.
    if (providers.gradleProperty("namida").orNull == "true") {
        id("com.android.application") version "8.9.2" apply false
        id("org.jetbrains.kotlin.android") version "2.1.20" apply false
        id("dev.flutter.flutter-plugin-loader") version "1.0.0" apply false
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(if (providers.gradleProperty("namida").orNull == "true")
        RepositoriesMode.PREFER_PROJECT else RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PhoneBridge"
include(":app")

// Keep the existing lightweight build available while the native Namida preview
// is verified. The integration build compiles the actual application sources.
if (providers.gradleProperty("namida").orNull == "true") {
    include(":namida")
    project(":namida").projectDir = file("integrations/namida/android/embedded")
    val dependencies = file("integrations/namida/.flutter-plugins-dependencies")
    check(dependencies.exists()) { "Run scripts/namida-flutter.ps1 pub get first." }
    @Suppress("UNCHECKED_CAST")
    val parsed = groovy.json.JsonSlurper().parse(dependencies) as Map<String, Any>
    @Suppress("UNCHECKED_CAST")
    val plugins = (parsed["plugins"] as Map<String, Any>)["android"] as List<Map<String, Any>>
    for (plugin in plugins) {
        if (plugin["native_build"] == false) continue
        val name = plugin["name"] as String
        include(":$name")
        project(":$name").projectDir = file("${plugin["path"]}/android")
    }
}
