import dev.nucleusframework.desktop.application.dsl.CompressionLevel
import dev.nucleusframework.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.nucleus)
    alias(libs.plugins.dependency.analysis)
}

group = "com.meet"

// Helpers to read version name and code dynamically
fun resolveAppVersionName(): String {
    // 1. Check CI/CD environment variable
    val envVersion = System.getenv("VERSION_NAME") ?: System.getenv("APP_VERSION")
    if (!envVersion.isNullOrBlank()) {
        return envVersion
    }

    // 2. Check Gradle project property (e.g. -PversionName=1.3.0)
    val propVersion = project.findProperty("versionName")?.toString()
    if (!propVersion.isNullOrBlank()) {
        return propVersion
    }

    // 3. Load from props.properties
    val propsFile = project.file("src/jvmMain/resources/props.properties")
    if (propsFile.exists()) {
        val props = Properties()
        try {
            propsFile.inputStream().use { props.load(it) }
            val version = props.getProperty("version")
            if (!version.isNullOrBlank()) {
                return version
            }
        } catch (_: Exception) {}
    }

    // 4. Default fallback
    return "1.3.0"
}

fun resolveAppVersionCode(): Int {
    val ciBuildNumber = System.getenv("GITHUB_RUN_NUMBER") ?: System.getenv("VERSION_CODE")
    return ciBuildNumber?.toIntOrNull() ?: 1
}

val appVersionName = resolveAppVersionName()
val appVersionCode = resolveAppVersionCode()


java {
    toolchain {
        vendor = JvmVendorSpec.JETBRAINS
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
}

kotlin {
    jvmToolchain {
        vendor = JvmVendorSpec.JETBRAINS
        languageVersion = JavaLanguageVersion.of(25)
    }
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }
    sourceSets {
        commonMain.dependencies {
            // Compose Multiplatform - UI Framework
            implementation(libs.runtime)                    // Compose runtime for state management
            implementation(libs.foundation)                 // Foundation layouts and components
            implementation(libs.ui)                        // Core UI components
            implementation(libs.ui.tooling.preview)        // Compose @Preview annotation
            implementation(libs.components.resources)       // Resource handling

            // Lifecycle - ViewModel and state management
            implementation(libs.androidx.lifecycle.viewmodel.compose)         // ViewModel for business logic
            implementation(libs.androidx.lifecycle.runtime.compose)   // Lifecycle-aware Compose

            // Material Design 3 - Enhanced design system
            implementation(libs.material3)                  // Material3 design system
            implementation(libs.material3.adaptive.navigation.suite) // Material3 adaptive design suite
            implementation(libs.material.icons.extended) // Extended Material icons
            implementation(libs.material.kolor.material3)
            implementation(libs.multiplatform.markdown.renderer)
            implementation(libs.multiplatform.markdown.renderer.m3)

            // Navigation - Type-safe screen navigation
            implementation(libs.androidx.navigation.compose)   // Compose navigation

            // Local Storage - DataStore for preferences
            implementation(libs.datastore.preferences)         // DataStore for user preferences
            implementation(libs.datastore.core)               // DataStore core functionality

            // Image Loading - Coil3 for loading images
            implementation(libs.coil.compose)                  // Coil3 Compose integration
            implementation(libs.coil.network.ktor3)           // Coil3 network loading with Ktor

            // Ktor Client
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)

            // Dependency Injection - Koin for DI
            api(libs.koin.core)                     // Koin dependency injection core
            implementation(libs.koin.compose)                  // Koin integration with Compose
            implementation(libs.koin.composeVM)                // Koin ViewModel integration

            // Serialization - JSON parsing
            implementation(libs.kotlinx.serialization.json)    // JSON serialization

            // Logging - Kermit for multiplatform logging
            implementation(libs.kermit)                        // TouchLab Kermit logger

            // File Handling - File kit for file handling
            implementation(libs.filekit.dialogs)                // File kit dialogs for file handling
            implementation(libs.filekit.dialogs.compose)        // File kit dialogs for Compose

            // Serialization/Deserialization of toml format
            implementation(libs.akuleshov7.ktoml.core)

            // Semantic Versioning library
            implementation(libs.github.z4kn4fein.semver)

            // Capture Analytics
            implementation(libs.posthog.kmp)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            // Nucleus Framework
            implementation(libs.nucleus.application)
            implementation(libs.nucleus.window.runtime)
            implementation(libs.nucleus.window.material3)
            implementation(libs.nucleus.updater.runtime)
            implementation(libs.nucleus.native.http.ktor)
            implementation(libs.nucleus.notification.common)
            runtimeOnly(libs.nucleus.notification.macos)
            runtimeOnly(libs.nucleus.notification.windows)
            runtimeOnly(libs.nucleus.notification.linux)
            implementation(libs.nucleus.taskbar.progress.tao)
            implementation(libs.nucleus.menu.macos)
            implementation(libs.nucleus.energy.manager)
            runtimeOnly(libs.nucleus.aot.runtime)
            implementation(libs.nucleus.system.color)
            implementation(libs.nucleus.tray)

            // Crash Report
            implementation(libs.sentry)

        }
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose {
    resources {
        packageOfResClass = "com.meet.dev.analyzer"
        generateResClass = always
    }
}

nucleus.application {
    mainClass = "com.meet.dev.analyzer.MainKt"
    nucleusOptimization = true
    nucleusOptimization {
        lastJdk = false // Keep the configured JDK 25 toolchain in CI and local builds
    }
    nativeDistributions {
        targetFormats(
            TargetFormat.Dmg, TargetFormat.Zip,       // macOS (Zip required for auto-update)
            TargetFormat.Nsis,                        // Windows (NSIS supports auto-update)
            TargetFormat.AppImage, TargetFormat.Deb   // Linux
        )
        packageName = "DevAnalyzer"
        packageVersion = appVersionName
        homepage = "https://github.com/Coding-Meet/DevAnalyzer"
        includeAllModules = true
        cleanupNativeLibs = true
        enableAotCache = System.getProperty("os.name").lowercase().contains("mac")
        compressionLevel = CompressionLevel.Maximum
        description = "Deep insights into your development environment."
        vendor = "Meet"

        copyright = "ⓒ 2025 Meet. All rights reserved."
        licenseFile.set(project.file("../LICENSE"))
        protocol("DevAnalyzer", "devanalyzer")

        publish {
            github {
                enabled = true
                owner = "Coding-Meet"
                repo = "DevAnalyzer"
            }
        }

        buildTypes.release.proguard {
            obfuscate = true
            optimize = true
            consumerRules = true
            configurationFiles.from(project.file("compose-desktop.pro"))
        }
        val iconsRoot = project.file("src/jvmMain/resources/icons/")
        macOS {
            iconFile.set(iconsRoot.resolve("app_logo.icns"))
            minimumSystemVersion = "12.0"
            bundleID = "com.meet.dev.analyzer"
            appCategory = "Productivity"
        }
        windows {
            iconFile.set(iconsRoot.resolve("app_logo.ico"))
            console = false
            includeAllModules = true
            nsis {
                oneClick = false
                perMachine = false
                allowElevation = true
                allowToChangeInstallationDirectory = true
                createDesktopShortcut = true
                createStartMenuShortcut = true
                runAfterFinish = true
            }
        }
        linux {
            iconFile.set(iconsRoot.resolve("app_logo.png"))
            shortcut = true
            appCategory = "Productivity"
            debMaintainer = "Meet <meetb2602@gmail.com>"
            modules("jdk.security.auth")
            appImage {
                compressionLevel = CompressionLevel.Normal
            }
        }
    }

    graalvm {
        isEnabled = true
        imageName = "DevAnalyzer"
    }
}
