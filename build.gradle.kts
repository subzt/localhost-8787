plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

if (providers.gradleProperty("namida").orNull == "true") {
    allprojects {
        if (path != ":" && path != ":app") {
            layout.buildDirectory.set(rootProject.layout.buildDirectory.dir("namida-plugins/$name"))
        }
        buildscript.configurations.configureEach {
            resolutionStrategy.force(
                "com.android.tools.build:gradle:8.9.2",
                "org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.20",
            )
        }
        repositories {
            google()
            mavenCentral()
            maven("https://jitpack.io")
            maven { url = rootProject.file("integrations/namida/android/app/repo").toURI() }
        }
    }
    subprojects {
        afterEvaluate {
            extensions.findByType(com.android.build.gradle.BaseExtension::class.java)?.let { android ->
                android.ndkVersion = "28.2.13676358"
                val sdk = android.compileSdkVersion?.removePrefix("android-")?.toIntOrNull()
                if (sdk != null && sdk < 36) android.compileSdkVersion(36)
                if (android is com.android.build.gradle.LibraryExtension) {
                    // Embedded libraries must retain their class names. Shrinking
                    // them separately can give unrelated classes the same name;
                    // the host release build owns the final whole-app shrink.
                    android.buildTypes.configureEach { isMinifyEnabled = false }
                }
                android.defaultConfig.ndk.abiFilters.apply {
                    clear()
                    add(if (providers.gradleProperty("namidaPreview").orNull == "true") "x86_64" else "arm64-v8a")
                }
            }
        }
    }
    // Flutter must attach its SDK extension to native plugins before Gradle
    // evaluates them; its library then waits for the host's build variants.
    project(":app").evaluationDependsOn(":namida")
    gradle.projectsEvaluated {
        allprojects {
            tasks.configureEach {
                if (name.startsWith("cargokitCargoBuild")) {
                    javaClass.getMethod("setTargetPlatforms", List::class.java).invoke(
                        this, listOf(if (providers.gradleProperty("namidaPreview").orNull == "true") "android-x64" else "android-arm64"),
                    )
                }
            }
        }
    }
}
