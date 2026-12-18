<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/screenshot/dark_mode_logo_background_transparent.svg" />
    <img alt="DevAnalyzer" src="docs/screenshot/light_mode_logo_background_transparent.svg" width="200" />
  </picture>
</p>

<h1 align="center">DevAnalyzer</h1>

<p align="center">
  <strong>Analyze, optimize, and clean your Android & Multiplatform development environment.</strong>
</p>

<p align="center">
  <a href="https://coding-meet.github.io/DevAnalyzer/"><strong>Visit Website</strong></a>
</p>

DevAnalyzer is a cross-platform desktop application built with Compose Multiplatform and Kotlin Multiplatform (KMP) to help Android and Kotlin Multiplatform developers understand, optimize, and maintain their development environment.

---

## Overview

- **Project Analyzer**: Analyze modules, Gradle configurations, and dependencies across Android, iOS, JVM, JS, Wasm, and Server targets.
- **Clean Build**: Scan projects for build folders across all modules and safely batch-delete them to reclaim space.
- **Workspace Analyzer**: Cross-reference installed Android SDKs, NDKs, CMake, Kotlin/Native toolchains, and Gradle resources with your projects to identify active and unused resources.
- **Storage Analyzer**: View storage consumed by Android SDKs, Gradle caches, Kotlin/Native toolchains (LLVM/LLDB), JDK, AVDs, and IDE data.
- **Settings**: Configure custom toolchain paths with smart discovery and manage privacy options.

---

## Features

### Project Analyzer

- Analyze Gradle modules, plugins, and dependencies for **Android, iOS, JVM, JS, Wasm, and Server** targets.
- List applied plugins and Version Catalog (`libs.versions.toml`) libraries.
- Browse source files (Kotlin, Java, XML) and project configuration scripts directly inside the app.
- Inspect project metadata including:
  - Kotlin & AGP Versions
  - Gradle & Gradle Wrapper versions
  - Compile, Target, and Min SDKs
  - NDK and CMake versions

### Clean Build

- Scan Gradle projects for module build folders.
- Display expandable project and module layout.
- Compute folder sizes in real-time.
- Perform batch deletion of selected build folders with a safety confirmation dialog.
- View space recovery summaries after cleaning.

### Workspace Analyzer

- Analyze multiple workspace directories simultaneously.
- Cross-reference installed Android SDKs, NDKs, CMake versions, Kotlin/Native toolchains, and Gradle resources across all projects.
- Automatically identify resources referenced by active projects.
- Detect unused resources that can be reviewed for cleanup:
  - Android SDK Platforms
  - SDK Build Tools
  - SDK Sources
  - NDK & CMake Versions
  - Gradle Wrapper Caches
  - Gradle Dependency Cache
  - Kotlin/Native Prebuilts
  - Gradle Toolchain JDKs
  - Android System Images
  - Android Virtual Devices

### Storage Analyzer

- View storage allocations across:
  - Android SDK (Platforms, Build Tools, Sources, System Images)
  - Gradle Caches (Wrappers, Global Dependency Cache `modules-2`)
  - Kotlin/Native Toolchains (Konan prebuilts, LLVM, LLDB)
  - Installed JDKs
  - Android Virtual Devices (AVD)
  - IDE Data (Android Studio and IntelliJ IDEA configuration/cache)
- Track real-time scan progress with elapsed timers.
- Support custom, non-standard JDK and IDE locations.

### Settings & Discovery

- **Smart Path Discovery**: Automatically discover JDK, Android SDK, and IDE installations, including custom locations.
- **Custom Path Configuration**: Manage paths for SDK, Gradle, Kotlin Native, JDK, Android Studio, and IntelliJ.
- **Path Validation**: Automatic validation with one-click reset options.
- **Appearance**: Toggle **Use System Accent Color** to dynamically adapt the Material 3 theme and harmonized category colors to your OS accent color.
- **Privacy Controls**: Toggle local crash logging, anonymous crash reporting, and usage analytics.

---

## Privacy & Analytics

Privacy is a core design principle of DevAnalyzer:

- **Local Processing**: All analysis runs locally. Your code, project names, and file paths are never uploaded.
- **Optional Analytics**: You can opt in or out of anonymous analytics at any time.
- **Zero PII**: No email addresses, personal details, or sensitive metadata are tracked.
- **Anonymous by Design**: Analytics are configured to remain completely anonymous. No user identification or personal information is collected.

---

## Feedback & Updates

- **In-App Feedback**: Rate the app, suggest features, and report issues using the built-in feedback dialog.
- **In-App Auto-Updates**: Silently checks for new GitHub releases on startup, displays release notes, and supports one-click **Install & Restart** with delta downloads in packaged builds.

---

## Tech Stack

| Category                 | Libraries & Tools                         |
| ------------------------ |-------------------------------------------|
| **Framework**            | Compose Multiplatform + Nucleus 3.0       |
| **Language**             | Kotlin 2.x (Multiplatform)                |
| **Design System**        | Material 3 with Adaptive Navigation Suite + MaterialKolor (Dynamic OS Accent & Harmonized Colors) |
| **Desktop Integration**  | Nucleus (Tao Windowing, Dark Mode, System Accent Color, System Tray, Taskbar Progress, Native Notifications, Energy Manager, macOS Menu Bar) |
| **Runtime & Startup**    | JDK 25 + Nucleus AOT Cache + GraalVM Native Image support |
| **Dependency Injection** | Koin                                      |
| **Network**              | Ktor + Nucleus Native HTTP (OS Trust Store) |
| **Auto-Update**          | Nucleus Updater (GitHub Releases + Delta) |
| **Navigation**           | Jetpack Navigation Compose + Deep Links (`devanalyzer://`) |
| **Image Loading**        | Coil3                                     |
| **Local Storage**        | DataStore (Core + Preferences)            |
| **File Handling**        | FileKit                                   |
| **Semantic Versioning**  | SemVer                                    |
| **Testing**              | `kotlin.test` + `kotlinx-coroutines-test` (`jvmTest`) |
| **Build Health**         | Dependency Analysis Gradle Plugin         |
| **Analytics**            | PostHog JVM (Anonymous Analytics)         |
| **Crash Reporting**      | Sentry JVM (Optional)                     |

---

## How to Run

### Run from Source

If you want to build and run the app from source:

**macOS / Linux**

```shell
./gradlew :composeApp:run
```

**Windows**

```shell
.\gradlew.bat :composeApp:run
```

### Run Tests

```shell
./gradlew :composeApp:jvmTest
```

### Run Bundled App / Package

To test native macOS notifications and packaged behavior locally:

```shell
./gradlew :composeApp:runDistributable
```

To build JVM installers (with AOT Cache enabled) for your current OS:

```shell
./gradlew :composeApp:packageDistributionForCurrentOS
```

To run or package as a **GraalVM Native Image**:

```shell
./gradlew :composeApp:runGraalvmNative
./gradlew :composeApp:packageGraalvmNativeDistributionForCurrentOS
```

### Installation Packages

Download the latest release from the [Releases](https://github.com/Coding-Meet/DevAnalyzer/releases) page.

- **Windows**: Download the `.exe` (NSIS) installer (supports differential auto-updates; if upgrading from an older `.msi` version, install once manually).
- **macOS**: Download the `.dmg` file (`.zip` is also published for in-app auto-updates).
  > **Note on macOS Notarization**: DevAnalyzer is currently not notarized by Apple. Because of
  this, macOS Gatekeeper may block the app when first opened with a warning that the app cannot be
  opened because the developer cannot be verified.
  >
  > If blocked by security settings, go to **System Settings → Privacy & Security → Allow Anyway**
  to run.
  >
  > Alternatively, you can right-click the app in Finder, select **Open**, and click **Open** in the
  dialog prompt, or remove the quarantine attribute by running the following command in Terminal:
  > ```shell
  > xattr -dr com.apple.quarantine /Applications/DevAnalyzer.app
  > ```
- **Linux**: Install the `.deb` package or run the `.AppImage`:
  ```shell
  sudo dpkg -i devanalyzer_1.4.1-1_amd64.deb
  ```

---

## Release & Maintainer Guide

### 1. Verify Before Release

```shell
./gradlew :composeApp:checkRuntime :composeApp:jvmTest
```

### 2. Local Packaging & Native Checks

```shell
# Run bundled app (macOS notifications & packaged runtime)
./gradlew :composeApp:runDistributable

# Build release JVM installers for current OS (override version if needed)
./gradlew :composeApp:packageReleaseDistributionForCurrentOS -PversionName=1.4.1

# Build & test GraalVM native image
./gradlew :composeApp:runGraalvmNative
./gradlew :composeApp:packageGraalvmNativeDistributionForCurrentOS
```

### 3. Publish a Release via GitHub Actions

Pushing a `v*` tag triggers [build-desktop.yml](.github/workflows/build-desktop.yml), which builds macOS (`.dmg`, `.zip`), Windows (`.exe` NSIS), and Linux (`.deb`, `.AppImage`) packages along with `latest*.yml` auto-update feeds and creates a draft GitHub Release:

```shell
git tag v1.4.1
git push origin v1.4.1
```

Once the workflow finishes, review the draft release on GitHub and click **Publish release**.

---

## Support

If this project helped you, please give it a star! ⭐

<a href="https://www.buymeacoffee.com/codingmeet" target="_blank">
<img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me A Coffee" width="160">
</a>

Your support is greatly appreciated.
